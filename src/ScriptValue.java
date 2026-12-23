/**
 * A tagged value on the script interpreter's stack. The interpreter converts
 * between the representations, so several of them can be valid at once.
 */
public class ScriptValue {
    /** Type tag: 1 = byte, 3 = string, 4 = boolean; 6 and 10 are also byte-valued. */
    public byte type = 1;
    public StringBuffer stringValue = new StringBuffer();
    public byte byteValue = 0;
    public boolean booleanValue = false;
}
