/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package com.sounaks.mobile.planethour;

/**
 *
 * @author Sounak Choudhury
 */
public class Cell
{
    protected int X, Y, WIDTH, HEIGHT;
    protected int prevX, prevY;
    
    public Cell(int x, int y, int width, int height)
    {
        this.X=x;
        this.Y=y;
        this.WIDTH=width;
        this.HEIGHT=height;
        prevX=0;
        prevY=0;
    }

    /**
     * @return the X
     */
    public int getX() {
        return X;
    }

    /**
     * @param X the X to set
     */
    public void setX(int X) {
        this.X = X;
    }

    /**
     * @return the Y
     */
    public int getY() {
        return Y;
    }

    /**
     * @param Y the Y to set
     */
    public void setY(int Y) {
        this.Y = Y;
    }

    /**
     * @return the WIDTH
     */
    public int getWidth() {
        return WIDTH;
    }

    /**
     * @param WIDTH the WIDTH to set
     */
    public void setWidth(int WIDTH) {
        this.WIDTH = WIDTH;
    }

    /**
     * @return the HEIGHT
     */
    public int getHeight() {
        return HEIGHT;
    }

    /**
     * @param HEIGHT the HEIGHT to set
     */
    public void setHeight(int HEIGHT) {
        this.HEIGHT = HEIGHT;
    }
    
    public boolean translate(int x, int y)
    {
        if(prevX!=0 || prevY!=0) return false;
        prevX=X;
        prevY=Y;
        X+=x;
        Y+=y;
        return true;
    }
    
    public boolean reset()
    {
        if(prevX==0 && prevY==0) return false;
        X=prevX;
        Y=prevY;
        return true;
    }
}
