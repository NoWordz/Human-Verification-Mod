import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Check the transparent, in-game snapshots saved by -PigPage without starting another client. */
public final class PigCheck {
    public static void main(String[] args)throws Exception{
        for(String name:new String[]{"normal","swapped"}){
            var pixels=ImageIO.read(Path.of(args[0],name+".png").toFile());
            int size=pixels.getWidth();
            int left=size,right=-1,top=size,bottom=-1;
            for(int x=0;x<size;x++)for(int y=0;y<size;y++)if((pixels.getRGB(x,y)>>>24)!=0){
                left=Math.min(left,x);right=Math.max(right,x);top=Math.min(top,y);bottom=Math.max(bottom,y);
            }
            System.out.println(name+": "+left+","+top+" to "+right+","+bottom);
            // An 88px square is centered in the 104x82 cell with a 3px border.
            if(left<=0||right>=size-1||top*88<6*size||(size-bottom-1)*88<6*size||right<=left||bottom<=top)
                throw new AssertionError("empty, clipped or outside tile inset");
            if(name.equals("normal")?right-left<=bottom-top:bottom-top<=right-left)throw new AssertionError("wrong proportions");
        }
    }
}
