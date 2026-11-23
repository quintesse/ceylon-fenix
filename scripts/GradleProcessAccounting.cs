using System;
using System.ComponentModel;
using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;

public static class GradleProcessAccounting
{
    private const uint CreateSuspended = 0x00000004;
    private const int JobObjectBasicAccountingInformation = 1;
    private const uint Infinite = 0xffffffff;

    public sealed class Measurement
    {
        public int ExitCode;
        public double WrapperWallSeconds;
        public double ProcessTreeWallSeconds;
        public double UserCpuSeconds;
        public double KernelCpuSeconds;
        public uint ProcessCount;
    }

    public static Measurement Run(string executable, string arguments, string directory)
    {
        IntPtr job = CreateJobObject(IntPtr.Zero, null);
        if (job == IntPtr.Zero) throw NativeError("CreateJobObject");

        var process = new ProcessInformation();
        try
        {
            var startup = new StartupInformation { Size = Marshal.SizeOf(typeof(StartupInformation)) };
            var command = new StringBuilder("\"" + executable + "\" " + arguments);
            var stopwatch = Stopwatch.StartNew();
            if (!CreateProcess(executable, command, IntPtr.Zero, IntPtr.Zero, true,
                CreateSuspended, IntPtr.Zero, directory, ref startup, out process))
                throw NativeError("CreateProcess");

            // Assign before resuming so descendants inherit the job from the start.
            if (!AssignProcessToJobObject(job, process.Process))
            {
                var error = NativeError("AssignProcessToJobObject");
                TerminateProcess(process.Process, 1);
                throw error;
            }
            if (ResumeThread(process.Thread) == Infinite)
            {
                var error = NativeError("ResumeThread");
                TerminateProcess(process.Process, 1);
                throw error;
            }

            if (WaitForSingleObject(process.Process, Infinite) != 0)
                throw NativeError("WaitForSingleObject");
            double wrapperWall = stopwatch.Elapsed.TotalSeconds;
            uint exitCode;
            if (!GetExitCodeProcess(process.Process, out exitCode))
                throw NativeError("GetExitCodeProcess");

            // The daemon can still be shutting down after the wrapper exits.
            // The kernel retains CPU totals for children that already exited.
            AccountingInformation accounting;
            do
            {
                if (!QueryInformationJobObject(job, JobObjectBasicAccountingInformation,
                    out accounting, Marshal.SizeOf(typeof(AccountingInformation)), IntPtr.Zero))
                    throw NativeError("QueryInformationJobObject");
                if (accounting.ActiveProcesses == 0) break;
                Thread.Sleep(50);
            } while (true);

            return new Measurement
            {
                ExitCode = unchecked((int)exitCode),
                WrapperWallSeconds = wrapperWall,
                ProcessTreeWallSeconds = stopwatch.Elapsed.TotalSeconds,
                UserCpuSeconds = TimeSpan.FromTicks(accounting.UserTime).TotalSeconds,
                KernelCpuSeconds = TimeSpan.FromTicks(accounting.KernelTime).TotalSeconds,
                ProcessCount = accounting.TotalProcesses
            };
        }
        finally
        {
            if (process.Thread != IntPtr.Zero) CloseHandle(process.Thread);
            if (process.Process != IntPtr.Zero) CloseHandle(process.Process);
            CloseHandle(job);
        }
    }

    private static Win32Exception NativeError(string operation)
    {
        int code = Marshal.GetLastWin32Error();
        return new Win32Exception(code, operation + ": " + new Win32Exception(code).Message);
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct AccountingInformation
    {
        public long UserTime, KernelTime, PeriodUserTime, PeriodKernelTime;
        public uint PageFaultCount, TotalProcesses, ActiveProcesses, TerminatedProcesses;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct StartupInformation
    {
        public int Size;
        public IntPtr Reserved, Desktop, Title;
        public int X, Y, XSize, YSize, XCountChars, YCountChars, FillAttribute, Flags;
        public short ShowWindow, ReservedSize;
        public IntPtr ReservedBytes, StandardInput, StandardOutput, StandardError;
    }

    [StructLayout(LayoutKind.Sequential)]
    private struct ProcessInformation
    {
        public IntPtr Process, Thread;
        public uint ProcessId, ThreadId;
    }

    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern IntPtr CreateJobObject(IntPtr attributes, string name);

    [DllImport("kernel32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern bool CreateProcess(string application, StringBuilder command,
        IntPtr processAttributes, IntPtr threadAttributes, bool inheritHandles, uint flags,
        IntPtr environment, string directory, ref StartupInformation startup, out ProcessInformation process);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool AssignProcessToJobObject(IntPtr job, IntPtr process);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern uint ResumeThread(IntPtr thread);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool TerminateProcess(IntPtr process, uint exitCode);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern uint WaitForSingleObject(IntPtr handle, uint milliseconds);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool GetExitCodeProcess(IntPtr process, out uint exitCode);

    [DllImport("kernel32.dll", SetLastError = true)]
    private static extern bool QueryInformationJobObject(IntPtr job, int informationClass,
        out AccountingInformation information, int length, IntPtr returnLength);

    [DllImport("kernel32.dll")]
    private static extern bool CloseHandle(IntPtr handle);
}
