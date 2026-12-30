import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Changes two things in the compiled game that work on a phone but not in current Java.
 * The source has to stay as it is to match the original, so this changes the calls in the
 * class files of the port instead.
 *
 * Files: the game asks the class of a string for them, with
 * "".getClass().getResourceAsStream(name). On a phone that finds the files of the game,
 * but a current Java only looks among its own. These calls go to port.Resources.
 *
 * Text: the game turns bytes into text and back without naming a character set. Phones
 * use ISO 8859-1 and current Java UTF-8, which loses all letters with accents. These calls
 * get the character set as an extra argument.
 *
 * Usage: java AdaptGame.java CLASS_FILE...
 */
public class AdaptGame {
    /** How many calls the source has; anything else means that some were missed. */
    static final int EXPECTED_FILES = 6;
    static final int EXPECTED_TEXTS = 6;

    static final ClassDesc CHARSET = ClassDesc.of("java.nio.charset.Charset");
    static final ClassDesc CHARSETS = ClassDesc.of("java.nio.charset.StandardCharsets");

    static int files;
    static int texts;

    public static void main(String[] args) throws Exception {
        ClassFile classFile = ClassFile.of();
        ClassDesc input = ClassDesc.of("java.io.InputStream");
        MethodTypeDesc type = MethodTypeDesc.of(input, ConstantDescs.CD_Class, ConstantDescs.CD_String);
        ClassTransform transform = ClassTransform.transformingMethodBodies((code, element) -> {
            if (element instanceof InvokeInstruction call && call.owner().asInternalName().equals("java/lang/Class")
                    && call.name().equalsString("getResourceAsStream")) {
                code.invokestatic(ClassDesc.of("port.Resources"), "open", type);
                files++;
            } else if (element instanceof InvokeInstruction call && convertsText(call)) {
                MethodTypeDesc old = call.typeSymbol();
                code.getstatic(CHARSETS, "ISO_8859_1", CHARSET);
                code.invoke(call.opcode(), ConstantDescs.CD_String, call.name().stringValue(),
                        old.insertParameterTypes(old.parameterCount(), CHARSET), false);
                texts++;
            } else {
                code.with(element);
            }
        });
        for (String name : args) {
            Path file = Path.of(name);
            Files.write(file, classFile.transformClass(classFile.parse(file), transform));
        }
        check("getResourceAsStream", EXPECTED_FILES, files);
        check("new String and getBytes", EXPECTED_TEXTS, texts);
    }

    /** new String(bytes), new String(bytes, offset, count) or getBytes(). */
    private static boolean convertsText(InvokeInstruction call) {
        if (!call.owner().asInternalName().equals("java/lang/String")) {
            return false;
        }
        String method = call.name().stringValue() + call.type().stringValue();
        return method.equals("<init>([B)V") || method.equals("<init>([BII)V") || method.equals("getBytes()[B");
    }

    private static void check(String calls, int expected, int found) {
        if (found != expected) {
            System.err.println("Expected " + expected + " calls of " + calls + ", but found " + found);
            System.exit(1);
        }
    }
}
