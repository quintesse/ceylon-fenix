public class HandControl {
 public static void main(String[] args){long written=0; long cursor=1; boolean more=true;
 loop: for(;more;more=cursor!=6,cursor=more?cursor+1:cursor){final long id=cursor;
 String raw=demo.Records.read(id); if(raw!=null){if(raw.equals("STOP")){break loop;}if(raw.equals("")){continue loop;}
 demo.Records.write(""+id+":"+raw);written=written+1;}else{continue loop;}}
 System.out.println("written: "+written);System.out.println("reads: "+demo.Records.calls());
 }}