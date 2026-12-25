import com.dme.aviation.instrument.CrossNeedleGeometry;
public class CrossNeedleGeometryTest {
    public static void main(String[] args){
        if(CrossNeedleGeometry.offset(0)!=0 || CrossNeedleGeometry.offset(1)!=82 || CrossNeedleGeometry.offset(-2)!=-82 || !Float.isNaN(CrossNeedleGeometry.offset(Double.NaN)))throw new AssertionError("offset");
        float max=CrossNeedleGeometry.halfSpan(82,131);
        if(max<100 || max>=131 || CrossNeedleGeometry.halfSpan(0,131)!=131)throw new AssertionError("span");
        System.out.println("Cross-pointer travel, neutral, mechanical stops and chord geometry passed");
    }
}
