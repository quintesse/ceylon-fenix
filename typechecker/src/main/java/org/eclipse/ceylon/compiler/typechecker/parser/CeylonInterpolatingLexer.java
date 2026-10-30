/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.compiler.typechecker.parser;

import java.io.IOException;
import java.io.StringReader;

import org.antlr.runtime.ANTLRReaderStream;
import org.antlr.runtime.CommonToken;
import org.antlr.runtime.Token;
import org.antlr.runtime.TokenSource;

/**
 * Responsible for re-lexing the stream of tokens produced
 * by the ANTLR grammar, scanning STRING_LITERAL tokens
 * for \(expression) style interpolated strings.
 */
public final class CeylonInterpolatingLexer implements TokenSource {
    
    private final CeylonLexer lexer;
    private int tokenIndex;
    private Token interpolatedStringToken;
    private int currentIndexInStringToken;
    private CeylonLexer interpolatedExpressionLexer;
    private int interpolatedExpressionStart;
    private int interpolatedExpressionLineOffset;
    private int interpolatedExpressionColumnOffset;
    
    public CeylonInterpolatingLexer(CeylonLexer lexer) {
        this.lexer = lexer;
    }

    // Recovered lexers may skip input without emitting a token. Anchor every
    // replacement token to the original string, never to previously emitted text.
    private void initToken(CommonToken token, int relativeStart) {
        int line = interpolatedStringToken.getLine();
        int column = interpolatedStringToken.getCharPositionInLine();
        String text = interpolatedStringToken.getText();
        for (int i = 0; i < relativeStart; i++) {
            if (text.charAt(i) == '\n') { line++; column = 0; }
            else column++;
        }
        token.setTokenIndex(tokenIndex++);
        token.setLine(line);
        token.setCharPositionInLine(column);
        int start = ((CommonToken) interpolatedStringToken).getStartIndex() + relativeStart;
        token.setStartIndex(start);
        token.setStopIndex(start + token.getText().length() - 1);
    }

    private int findOpeningParen(String text, int from) {
        for (int i=from, s=text.length()-1; i<s; i++) {
            char ch = text.charAt(i);
            if (ch=='\\' && text.length()>i+2) {
                char nx = text.charAt(i+1);
                if (nx=='{') {
                    char fc = text.charAt(i+2);
                    if (fc!='#') {
                        if (fc <'A' || fc>'Z') {
                            return i;
                        }
                        for (int j=i+2;j<text.length();j++) {
                            char nc = text.charAt(j);
                            if (nc=='}') {
                                break;
                            }
                            else if ((nc <'A' || nc>'Z')
                                    && (nc <'0' || nc>'9') 
                                    && nc!='-' 
                                    && nc!=' '
                                    && nc!='(' && nc!=')') {
                                return i;
                            }
                        }
                    }
                }
                i++; //else skip the escaped char
            }
        }
        return -1;
    }

    private int findMatchingCloseParen(String text, int from) {
        if (from<0) return -1;
        int depth = 0;
        boolean quoted = false; //i.e. single quoted (can't nest double-quoted strings)
        for (int i=from+2, s=text.length(); i<s; i++) {
            char ch = text.charAt(i);
            if (!quoted) {
                if (ch=='{') depth++;
                if (ch=='}') depth--;
            }
            if (ch=='\\' && quoted) {
                i++; //ignore the escaped char inside quotes
            }
            if (ch=='\'') {
                quoted = !quoted;
            }
            if (depth<0) return i;
        }
        return -1;
    }

    @Override
    public Token nextToken() {
        if (interpolatedExpressionLexer != null) {
            Token token = interpolatedExpressionLexer.nextToken();
            if (token.getType()==CeylonLexer.EOF) {
                interpolatedExpressionLexer = null;
            }
            else {
                CommonToken t = new CommonToken(token);
                t.setTokenIndex(tokenIndex++);
                t.setLine(token.getLine() + interpolatedExpressionLineOffset);
                if (token.getLine() == 1) {
                    t.setCharPositionInLine(token.getCharPositionInLine() + interpolatedExpressionColumnOffset);
                }
                int indexOffset = ((CommonToken) interpolatedStringToken).getStartIndex()
                        + interpolatedExpressionStart;
                t.setStartIndex(indexOffset + ((CommonToken) token).getStartIndex());
                t.setStopIndex(indexOffset + ((CommonToken) token).getStopIndex());
                return t;
            }
        }
        
        if (interpolatedStringToken!=null) {
            String text = interpolatedStringToken.getText();
            int start = findOpeningParen(text, currentIndexInStringToken);
            int end = findMatchingCloseParen(text, start);
            if (start<0 || end<0) {
                CommonToken endToken = 
                        new CommonToken(CeylonLexer.STRING_END, 
                                text.substring(currentIndexInStringToken));
                initToken(endToken, currentIndexInStringToken);
                interpolatedStringToken = null;
                return endToken;
            }
            else {
                CommonToken midToken = 
                        new CommonToken(CeylonLexer.STRING_MID, 
                                text.substring(currentIndexInStringToken, start+2));
                initToken(midToken, currentIndexInStringToken);
                createInterpolatedLexer(text, start, end);
                return midToken;
            }
        }
        
        CommonToken token = (CommonToken) lexer.nextToken();
        token.setTokenIndex(tokenIndex++);
        
        if (token.getType()!=CeylonLexer.STRING_LITERAL) {
            return token;
        }
        
        String text = token.getText();
        int start = findOpeningParen(text, 0);
        int end = findMatchingCloseParen(text, start);
        if (start<0 || end<0) {
            return token;
        }
        
        CommonToken startToken = 
                new CommonToken(CeylonLexer.STRING_START, 
                        text.substring(0, start+2));
        interpolatedStringToken = token;
        initToken(startToken, 0);
        createInterpolatedLexer(text, start, end);
        return startToken;
    }

    private void createInterpolatedLexer(String text, int start, int end) {
        interpolatedExpressionStart = start + 2;
        String substring = text.substring(start+2, end);
        int originLine = interpolatedStringToken.getLine();
        int originColumn = interpolatedStringToken.getCharPositionInLine();
        for (int i = 0; i < start + 2; i++) {
            if (text.charAt(i) == '\n') { originLine++; originColumn = 0; }
            else originColumn++;
        }
        interpolatedExpressionLineOffset = originLine - 1;
        interpolatedExpressionColumnOffset = originColumn;
        final int lineOffset = originLine - 1;
        final int columnOffset = originColumn;
        final int indexOffset = ((CommonToken) interpolatedStringToken).getStartIndex() + start + 2;
        try {
            interpolatedExpressionLexer = 
                    new CeylonLexer(new ANTLRReaderStream(
                            new StringReader(substring))) {
                        @Override
                        public void displayRecognitionError(String[] names, org.antlr.runtime.RecognitionException error) {
                            if (error.line == 1) error.charPositionInLine += columnOffset;
                            error.line += lineOffset;
                            error.index += indexOffset;
                            lexer.getErrors().add(new LexError(this, error, names));
                        }
                    };
        } catch (IOException e) {
            interpolatedStringToken = null;
            interpolatedExpressionLexer = null;
        }
        currentIndexInStringToken = end;
    }

    @Override
    public String getSourceName() {
        return lexer.getSourceName();
    }
}