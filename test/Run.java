import javax.imageio.ImageIO; import java.io.File;
public class Run{public static void main(String[] a)throws Exception{for(String f:a){var i=ImageIO.read(new File(f));int w=i.getWidth(),h=i.getHeight();
 var r=com.arenalyrics.HeroDetector.find(i.getRGB(0,0,w,h,null,0,w),w,h);
 System.out.println(f+" "+(r==null?"-1 -1":(int)r[0]+" "+(int)r[1]));}}}
