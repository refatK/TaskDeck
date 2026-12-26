package org.taskdeck.app;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** Touch close button drawn in a task card's top-right corner (card foreground). The tappable corner is larger than the drawn glyph. */
final class CardCloseButton extends Drawable {
    final Drawable glyph;final Paint disc=new Paint(Paint.ANTI_ALIAS_FLAG);final int size,inset;
    CardCloseButton(int text,int surface,int size,int inset){glyph=new ActionGlyph("close",text);disc.setColor(surface);this.size=size;this.inset=inset;}
    /** Side of the square top-right corner that closes the app: up to target, but never more than half the card. */
    static int corner(int width,int height,int target){return Math.max(1,Math.min(target,Math.min(width,height)/2));}
    static boolean hit(int width,int height,float x,float y,int target){int side=corner(width,height,target);return x>=width-side&&x<=width&&y>=0&&y<=side;}
    @Override public void draw(Canvas canvas){Rect b=getBounds();int s=Math.min(size,Math.min(b.width(),b.height())/2),right=b.right-inset,top=b.top+inset;canvas.drawCircle(right-s/2f,top+s/2f,s/2f,disc);glyph.setBounds(right-s,top,right,top+s);glyph.draw(canvas);}
    @Override public void setAlpha(int alpha){disc.setAlpha(alpha);glyph.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){glyph.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
