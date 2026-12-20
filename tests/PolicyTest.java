package local.audioswitch;
public class PolicyTest {
    public static void main(String[] args) {
        assert Policy.remember(Policy.SPEAKERS, Policy.AUTO) == Policy.SPEAKERS;
        assert Policy.remember(Policy.ARC, Policy.AUTO) == Policy.ARC;
        assert Policy.remember(Policy.BLUETOOTH, Policy.SPEAKERS) == Policy.SPEAKERS;
        assert Policy.remember(Policy.BT_AND_SPEAKERS, Policy.ARC) == Policy.ARC;
        assert Policy.remember(-1, Policy.BLUETOOTH) == Policy.AUTO;

        int[] prevs = { Policy.AUTO, Policy.SPEAKERS, Policy.ARC, Policy.BLUETOOTH, -1 };
        for (int prev : prevs) {
            int expectedRestore = (prev > 0 && !Policy.isBluetooth(prev)) ? prev : Policy.AUTO;
            for (int i=0;i<8;i++) {
                boolean on=(i&1)!=0, connected=(i&2)!=0, returning=(i&4)!=0;
                int mode=Policy.choose(on,connected,returning,prev);
                assert (mode==Policy.BLUETOOTH) == (on && connected);
                assert (mode==expectedRestore) == (on && !connected && returning);
                assert (mode==Policy.KEEP) == (!on || (!connected && !returning));
            }
        }

        assert Policy.restoreTarget(Policy.AUTO, false) == Policy.ARC;
        assert Policy.restoreTarget(Policy.AUTO, true) == Policy.AUTO;
        assert Policy.restoreTarget(Policy.ARC, false) == Policy.AUTO;
        assert Policy.restoreTarget(Policy.ARC, true) == Policy.ARC;
        assert Policy.restoreTarget(Policy.SPEAKERS, false) == Policy.SPEAKERS;
        assert Policy.restoreTarget(Policy.SPEAKERS, true) == Policy.SPEAKERS;
        System.out.println("All universal routing and restore policy cases passed.");
    }
}
