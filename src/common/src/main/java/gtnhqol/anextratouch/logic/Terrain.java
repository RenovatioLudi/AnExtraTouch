package gtnhqol.anextratouch.logic;

/** What the wave and waterfall rules ask about the world. Unloaded places answer false to everything. */
public interface Terrain {

    boolean loaded(int x, int y, int z);

    /** Any water fluid, source or flowing. */
    boolean water(int x, int y, int z);

    boolean air(int x, int y, int z);

    /** A block that stops movement and is not a fluid. */
    boolean solid(int x, int y, int z);

    /** Water flowing straight down. */
    boolean fallingWater(int x, int y, int z);

    /** A water source. */
    boolean waterSource(int x, int y, int z);

    /** Water that is not falling and has no sideways flow. */
    boolean stillWater(int x, int y, int z);
}
