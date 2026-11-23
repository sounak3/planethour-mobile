/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

import java.util.Vector;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;

/**
 *
 * @author Sounak Choudhury
 */
class TextCell extends Cell
{
    protected int hPadding, vPadding, color;
    protected Font font, smallFont;
    protected String head, body;
    private Vector bodyVector, headVector, buffVector;
    private static boolean debug=false;
    protected int anchor, curLine;
    private int numBodyLines, numDisplayLines;
    private int fontSize;
    private int newX, newY;

    TextCell(int X, int Y, int width, int height, int hPadding, int vPadding, Font scrFont, String head, String body, int textColor)
    {
        super(X, Y, width, height);
        this.hPadding=hPadding;
        this.vPadding=vPadding;
        this.font=getHeadFont(scrFont);
        this.anchor=Graphics.TOP | Graphics.LEFT;
        this.head=head;
        this.body=body;
        this.color=textColor;
        if(debug) System.out.println("Cell: creation started...");
        // calculate small scrFont for body text
        smallFont = getBodyFont();
        if(debug) System.out.println("Cell: got body font");
        headVector = new Vector();
        bodyVector = new Vector();
        buffVector = new Vector();
        setHeadAndBodyTexts(head, body);
        if((anchor & Graphics.HCENTER) == Graphics.HCENTER)
        {
            newX = X + WIDTH/2;
            this.anchor = Graphics.TOP|Graphics.HCENTER;
        }
        else if((anchor & Graphics.RIGHT) == Graphics.RIGHT)
        {
            newX = X + WIDTH;
            this.anchor = Graphics.TOP|Graphics.RIGHT;
        }
        else if((anchor & Graphics.LEFT) == Graphics.LEFT)
        {
            newX = X;
            this.anchor = Graphics.TOP|Graphics.LEFT;
        }
        else
        {
            newX = X;
            this.anchor = Graphics.TOP|Graphics.LEFT;
        }

        if((anchor & Graphics.TOP) == Graphics.TOP) newY = Y;
        else if((anchor & Graphics.VCENTER) == Graphics.VCENTER) newY = Y+(headVector.size()*font.getHeight()+buffVector.size()*smallFont.getHeight())/2;
        else if((anchor & Graphics.BOTTOM) == Graphics.BOTTOM) newY = Y + HEIGHT;
        else newY = Y;
    }

    private void getLines(Vector toFill, String str, Font font)
    {
        toFill.removeAllElements();
        String tmpStr;
        StringBuffer buff=new StringBuffer();
        int spacePos=0;
        if (str == null)
        {
            if(debug) System.out.println("Cell.getLines(): null str");
        }
        else if(font.stringWidth(str) < WIDTH-hPadding)
        {
            if(debug) System.out.println("Cell.getLines(): only one line str");
            toFill.addElement(str);
        }
        else
        {
//            buff.setLength(0);
            for(int k = 0; k < str.length(); k++)
            {
                buff.append(str.charAt(k));
                if(str.charAt(k)==' ') spacePos = k;
                //if(debug) System.out.println("TextCell.getLines(): chars= "+k+":"+str.charAt(k));
                if(font.stringWidth(buff.toString()) > WIDTH-hPadding && k != spacePos || str.charAt(k)=='\n')
                {
                    buff.deleteCharAt(buff.length() - 1);
                    if(debug) System.out.println("Cell.getLines(): EXCEED!!!!!!!!!!!!!!!!!!!!!!! "+buff.toString());
                    if(debug) System.out.println("Cell.getLines(): Space Pos= "+spacePos);
                    if(spacePos==0)
                    {
                        if(debug) System.out.println("Cell.getLines(): line0="+buff.toString());
                        toFill.addElement(buff.toString());
                    }
                    else
                    {
                        tmpStr = buff.toString();
                        if(debug) System.out.println("Cell.getLines(): line="+tmpStr.substring(0, tmpStr.lastIndexOf(' ')));
                        toFill.addElement(new String(tmpStr.substring(0, tmpStr.lastIndexOf(' '))));
                        k = spacePos+1;
                    }
                    buff.setLength(0);
//                    buff.delete(0, buff.length());
                    spacePos=0;
                    if(str.charAt(k)!='\n') buff.append(str.charAt(k));
                }
            }
            if(buff.length() > 0) // flushing buff into vector
            {
                toFill.addElement(buff.toString());
                if(debug) System.out.println("Cell.getLines(): line#="+buff.toString());
            }
        }
//        buff.delete(0,buff.length());
        buff = null;
    }

    private Font getHeadFont(Font font)
    {
        int face = font.getFace();
        int size = font.getSize();
        int style=Font.STYLE_PLAIN;
        return Font.getFont(face, style, size);
    }

    public final Font getBodyFont()
    {
        int face = font.getFace();
        int size = font.getSize();
        int style= font.getStyle();
        if(size==Font.SIZE_LARGE) size=Font.SIZE_MEDIUM;
        else if(size==Font.SIZE_MEDIUM) size=Font.SIZE_SMALL;
        else if(size==Font.SIZE_SMALL) style=Font.STYLE_ITALIC;
//        if(font.isPlain()) style=Font.STYLE_ITALIC;
        else style=Font.STYLE_PLAIN;
        return Font.getFont(face, style, size);
    }

    public void changeFontSize(int pn)
    {
        int face = font.getFace();
        int size = font.getSize();
        int style= font.getStyle();
        pn = pn / Math.abs(pn);
        if(debug) System.out.println(pn);
        switch(size)
        {
            case Font.SIZE_LARGE:
                if(pn==-1) size = Font.SIZE_MEDIUM;
                else size = Font.SIZE_LARGE;
                break;
            case Font.SIZE_MEDIUM:
                if(pn==-1) size = Font.SIZE_SMALL;
                else size = Font.SIZE_LARGE;
                break;
            case Font.SIZE_SMALL:
                if(pn==-1) size = Font.SIZE_SMALL;
                else size = Font.SIZE_MEDIUM;
                break;
        }
        if(size == fontSize) return;
        this.font = getHeadFont(Font.getFont(face, style, size));
        this.smallFont = getBodyFont();
        setHeadAndBodyTexts(head, body);
    }

    public String getHeadText()
    {
        return head;
    }

    public String getBodyText()
    {
        return body;
    }

    public final void setHeadAndBodyTexts(String head, String body)
    {
        this.head=head;
        this.body=body;
        fontSize = font.getSize();
        int fontHeight = font.getHeight();
        int smallFontHeight = smallFont.getHeight();
        getLines(headVector, head, font);
        if(debug) System.out.println("Cell: head vector getLines() done");
        getLines(bodyVector, body, smallFont);
        if(debug) System.out.println("Cell: body vector getLines() done");
        getLines(buffVector, body, smallFont);
        if(headVector.size()>0 && bodyVector.size()>0)
        {
            while((headVector.size()*fontHeight)+(buffVector.size()*smallFontHeight) > HEIGHT-vPadding)
            {
                if(!buffVector.isEmpty()) buffVector.removeElement(buffVector.lastElement());
                else if(!headVector.isEmpty()) headVector.removeElement(headVector.lastElement());
            }
        }
        numBodyLines = bodyVector.size();
        numDisplayLines = buffVector.size();
        curLine=0;
        if(debug) System.out.println("Cell: creation done");
        if(debug) System.out.println("bodyVector.size()="+numBodyLines);
        if(debug) System.out.println("buffVector.size()="+numDisplayLines);
    }

    public void setAnchor(int anchor)
    {
        if((anchor & Graphics.HCENTER) == Graphics.HCENTER)
        {
            newX = X + WIDTH/2;
            this.anchor = Graphics.TOP|Graphics.HCENTER;
        }
        else if((anchor & Graphics.RIGHT) == Graphics.RIGHT)
        {
            newX = X + WIDTH;
            this.anchor = Graphics.TOP|Graphics.RIGHT;
        }
        else if((anchor & Graphics.LEFT) == Graphics.LEFT)
        {
            newX = X;
            this.anchor = Graphics.TOP|Graphics.LEFT;
        }
        else
        {
            newX = X;
            this.anchor = Graphics.TOP|Graphics.LEFT;
        }

        if((anchor & Graphics.TOP) == Graphics.TOP) newY = Y;
        else if((anchor & Graphics.VCENTER) == Graphics.VCENTER) newY = Y+(headVector.size()*font.getHeight()+buffVector.size()*smallFont.getHeight())/2;
        else if((anchor & Graphics.BOTTOM) == Graphics.BOTTOM) newY = Y + HEIGHT;
        else newY = Y;
    }

    public void setColor(int color)
    {
        this.color=color;
    }

    public boolean canScrollDown()
    {
        if((curLine+numDisplayLines)<numBodyLines) return true;
        else return false;
    }

    public boolean canScrollUp()
    {
         if(curLine>0) return true;
         else return false;
    }

    public void scrollDownOneLine()
    {
        if(canScrollDown())
        {
            curLine++;
            buffVector.removeElementAt(0);
            buffVector.addElement(bodyVector.elementAt(curLine+numDisplayLines-1));
        }
    }

    public void scrollUpOneLine()
    {
        if(canScrollUp())
        {
            curLine--;
            buffVector.removeElementAt(buffVector.size()-1);
            buffVector.insertElementAt(bodyVector.elementAt(curLine), 0);
        }
    }

    public void drawCell(Graphics g)
    {
        int firstLineLoc;
        Font fnt = g.getFont();
        g.setFont(font);
        int col = g.getColor();

        g.setColor(color);
//        g.drawRect(X, Y, WIDTH, HEIGHT);
        g.translate(newX, newY);
        for(int i=0; i<headVector.size(); i++)
        {
            g.drawString((String)headVector.elementAt(i), hPadding, vPadding + i*font.getHeight(), anchor);
        }
        firstLineLoc = font.getHeight()*headVector.size();
        g.setFont(smallFont);
        for(int i=0; i<buffVector.size(); i++)
        {
            g.drawString((String)buffVector.elementAt(i), hPadding, vPadding + firstLineLoc + i*smallFont.getHeight(), anchor);
        }
        g.setColor(col);
        g.setFont(fnt);
        g.translate(-newX, -newY);
    }
}
