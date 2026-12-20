package resonance;

/** Listener-centred first hits. Distances are in blocks, delays in seconds. */
public record Room(float wet, float decay, float brightness, float delay, float diffusion) {
    public static final Room OPEN = new Room(0, .16f, .65f, .01f, .8f);
    public static final int[] LEVELS = {0, 16, 64, 256, 1024, 2048};
    public interface Grid {
        // 0 = air, positive = relative reflectivity, negative = unloaded
        float surface(int x, int y, int z);
    }
    public record Point(double x, double y, double z) {}
    public Room blend(Room b, float a) {
        return new Room(wet+a*(b.wet-wet), decay+a*(b.decay-decay),
            brightness+a*(b.brightness-brightness), delay+a*(b.delay-delay),
            diffusion+a*(b.diffusion-diffusion));
    }
    public static final class Scan {
        private final Point at;
        private final int count;
        private int i, hits;
        private double sum, squares, energy, upper;
        public Scan(Point at, int count) { this.at=at; this.count=count; }
        public boolean advance(Grid grid, int budget) {
            for (int end=Math.min(count,i+budget); i<end; i++) {
                // Golden-angle sphere. All levels sample the same 48 block radius.
                double y=1-(2*i+1.0)/count, r=Math.sqrt(1-y*y), a=i*2.399963229728653;
                trace(grid,at,r*Math.cos(a),y,r*Math.sin(a),48,this);
            }
            return i==count;
        }
        void hit(double distance, float reflectivity, boolean above) {
            hits++; sum+=distance; squares+=distance*distance;
            energy+=reflectivity;
            if (above) upper+=reflectivity;
        }
        public Room result() {
            if (hits==0) return OPEN;
            double avg=sum/hits, hard=energy/hits, cover=(double)hits/count;
            double spread=Math.sqrt(Math.max(0,squares/hits-avg*avg))/(avg+.1);
            double ceiling=2*upper/count;
            double enclosure=Math.min(1,.64*Math.max(0,2*cover-1)+.36*ceiling);
            // Artistic mapping, not a measured RT60. A lone ground plane stays dry.
            return new Room((float)Math.min(.82,enclosure*hard*.96),
                (float)Math.min(5.5,.16+enclosure*hard*(.37+avg*.205)),
                (float)(.18+.75*hard), (float)Math.min(.24,.002+2*avg/343),
                (float)Math.max(.35,1-.55*spread));
        }
    }
    public static float obstruction(Grid grid, Point from, Point to) {
        double x=to.x-from.x,y=to.y-from.y,z=to.z-from.z;
        double n=Math.sqrt(x*x+y*y+z*z);
        if (!(n>1.2) || !Double.isFinite(n)) return 0;
        return trace(grid,from,x/n,y/n,z/n,Math.min(64,n-.55),null);
    }
    private static double first(double pos, int block, double dir) {
        if (dir==0) return Double.POSITIVE_INFINITY;
        return (block+(dir>0?1:0)-pos)/dir;
    }
    // 3D voxel traversal. Ties cross an edge or corner in one step.
    private static float trace(Grid grid, Point p, double dx, double dy, double dz, double limit, Scan scan) {
        int x=(int)Math.floor(p.x), y=(int)Math.floor(p.y), z=(int)Math.floor(p.z);
        double tx=first(p.x,x,dx), ty=first(p.y,y,dy), tz=first(p.z,z,dz);
        double sx=Math.abs(1/dx), sy=Math.abs(1/dy), sz=Math.abs(1/dz);
        float loss=0;
        for (;;) {
            double t=Math.min(tx,Math.min(ty,tz));
            if (!(t<limit)) return loss;
            if (tx==t) { x+=dx>0?1:-1; tx+=sx; }
            if (ty==t) { y+=dy>0?1:-1; ty+=sy; }
            if (tz==t) { z+=dz>0?1:-1; tz+=sz; }
            float f=grid.surface(x,y,z);
            if (f<0) return loss;
            if (f==0) continue;
            if (scan!=null) { scan.hit(t,f,dy>0); return 0; }
            loss+=.23f+.19f*f;
            if (loss>=1) return 1;
        }
    }
}
