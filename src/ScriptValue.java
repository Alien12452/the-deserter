/**
 * A tagged value on the script interpreter's stack. The interpreter converts
 * between the representations, so several of them can be valid at once.
 */
public class ScriptValue {
    /** One of Type, which says which value is the original one. Numbers of any kind are in byteValue. */
    public byte type = Type.BYTE;
    public StringBuffer stringValue = new StringBuffer();
    public byte byteValue = 0;
    public boolean booleanValue = false;
}
