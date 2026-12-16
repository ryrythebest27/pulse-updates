package ultrafps.pulse.ascension;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import ultrafps.pulse.gfx.Draw;

/** Native GUI geometry and oversampled TTF text; the board is never a scaled screenshot. */
public final class GroveCanvas {
 public final Draw draw=new Draw();private GuiGraphicsExtractor graphics;private float scale;private float[] clipping;
 private static final FontDescription.Resource REGULAR=new FontDescription.Resource(Identifier.fromNamespaceAndPath("pulse","ui"));
 private static final FontDescription.Resource BOLD=new FontDescription.Resource(Identifier.fromNamespaceAndPath("pulse","ui_bold"));
 public void begin(GuiGraphicsExtractor graphics,int width,int height,float scale){this.graphics=graphics;this.scale=scale;clipping=null;draw.begin(graphics,0,0,width,height);draw.origin(0,0,scale);}
 public void end(){draw.end();}
 public void layer(){draw.layer();}
 public void fill(float x,float y,float w,float h,int color){if(w>0&&h>0)draw.fill(x,y,x+w,y+h,color);}
 public void outline(float x,float y,float w,float h,float line,int color){draw.outline(x,y,x+w,y+h,line,color);}
 public void line(float x1,float y1,float x2,float y2,float width,int color){if(Math.abs(y2-y1)<.1)fill(Math.min(x1,x2),y1-width/2,Math.abs(x2-x1)+width,width,color);else if(Math.abs(x2-x1)<.1)fill(x1-width/2,Math.min(y1,y2),width,Math.abs(y2-y1)+width,color);}
 public void clip(float x,float y,float w,float h){clipping=new float[]{x,y,x+w,y+h};draw.scissorLocal(x,y,x+w,y+h);}
 public void unclip(){clipping=null;draw.noScissor();}
 public Component component(String value,boolean bold){return Component.literal(value).withStyle(style->style.withFont(bold?BOLD:REGULAR));}
 private float fontSize(float requested){float physical=scale*(float)Minecraft.getInstance().getWindow().getGuiScale();return physical>0?Math.max(requested,10.5f/(12*physical)):requested;}
 private Component sized(String value,boolean bold,float size){float physical=scale*(float)Minecraft.getInstance().getWindow().getGuiScale()*size;return physical<=2?component(value,bold):Component.literal(value).withStyle(style->style.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("pulse",bold?"ui_bold_hd":"ui_hd"))));}
 public float width(String value,float size,boolean bold){size=fontSize(size);return Minecraft.getInstance().font.width(sized(value,bold,size))*size;}
 public void text(String value,float x,float y,float size,int color,boolean bold){size=fontSize(size);text(sized(value,bold,size),x,y,size,color);}
 public void text(Component value,float x,float y,float size,int color){size=fontSize(size);float pixels=(float)Minecraft.getInstance().getWindow().getGuiScale();var pose=graphics.pose();pose.pushMatrix();pose.translate(Math.round(x*scale*pixels)/pixels,Math.round(y*scale*pixels)/pixels);pose.scale(scale*size);graphics.text(Minecraft.getInstance().font,value,0,0,color,false);pose.popMatrix();}
 public void center(String value,float x,float y,float size,int color,boolean bold){text(value,x-width(value,size,bold)/2,y,size,color,bold);}
 public void wrap(String value,float x,float y,float maxWidth,float size,int color,boolean bold,int maxLines){size=fontSize(size);String[] words=value.split(" ");String line="";int row=0;for(String word:words){String next=line.isEmpty()?word:line+" "+word;if(width(next,size,bold)>maxWidth&&!line.isEmpty()){text(line,x,y+row*15*size,size,color,bold);if(++row>=maxLines)return;line=word;}else line=next;}if(!line.isEmpty()&&row<maxLines)text(line,x,y+row*15*size,size,color,bold);}
 /** Native subpixel triangles instead of one-logical-pixel scanlines. */
 public void polygon(float[] xs,float[] ys,int color){
  java.util.List<float[]> points=new java.util.ArrayList<>();for(int i=0;i<xs.length;i++)points.add(new float[]{xs[i],ys[i]});
  if(clipping!=null)for(int edge=0;edge<4;edge++){
   java.util.List<float[]> out=new java.util.ArrayList<>();if(points.isEmpty())return;
   int axis=edge%2;float bound=clipping[edge];boolean lower=edge<2;float[] previous=points.getLast();boolean wasInside=lower?previous[axis]>=bound:previous[axis]<=bound;
   for(float[] point:points){boolean inside=lower?point[axis]>=bound:point[axis]<=bound;if(inside!=wasInside){float t=(bound-previous[axis])/(point[axis]-previous[axis]);out.add(new float[]{previous[0]+t*(point[0]-previous[0]),previous[1]+t*(point[1]-previous[1])});}if(inside)out.add(point);previous=point;wasInside=inside;}points=out;
  }
  if(points.size()<3)return;
  // Match Batch.rect's front-face order. The glider body used the opposite winding,
  // so the GPU culled its head/limbs while drawing the wings.
  double area=0;for(int i=0;i<points.size();i++){float[] p=points.get(i),q=points.get((i+1)%points.size());area+=(double)p[0]*q[1]-(double)q[0]*p[1];}
  if(area>0)java.util.Collections.reverse(points);
  var batch=((ultrafps.pulse.combat.mixin.CanvasBatchAccess)(Object)draw).pulse$base();float[] a=points.getFirst();
  for(int i=1;i<points.size()-1;i++){float[] b=points.get(i),d=points.get(i+1);batch.quad(draw.sx(a[0]),draw.sy(a[1]),draw.sx(b[0]),draw.sy(b[1]),draw.sx(d[0]),draw.sy(d[1]),draw.sx(d[0]),draw.sy(d[1]),color,color,color,color);}
 }
 public void sprite(Identifier texture,float x,float y,float size){var image=Minecraft.getInstance().getTextureManager().getTexture(texture);var pose=graphics.pose();pose.pushMatrix();pose.translate(x*scale,y*scale);pose.scale(scale);graphics.blit(image.getTextureView(),com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.renderpearl.api.textures.FilterMode.LINEAR),0,0,(int)size,(int)size,0,1,0,1);pose.popMatrix();}
 public void block(float x,float y,float width,float depth,float height,int color){polygon(new float[]{x-width,x,x,x-width},new float[]{y-height,y-height+depth,y+depth,y},shade(color,.63));polygon(new float[]{x,x+width,x+width,x},new float[]{y-height+depth,y-height,y,y+depth},shade(color,.83));polygon(new float[]{x-width,x,x+width,x},new float[]{y-height,y-height-depth,y-height,y-height+depth},shade(color,1.12));}
 public static int shade(int color,double factor){return color&0xff000000|Math.min(255,(int)((color>>16&255)*factor))<<16|Math.min(255,(int)((color>>8&255)*factor))<<8|Math.min(255,(int)((color&255)*factor));}
}
