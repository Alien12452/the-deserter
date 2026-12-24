import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Makes the compiled game load its files through port.Resources.
 *
 * The game asks the class of a string for them: "".getClass().getResourceAsStream(name).
 * On a phone that finds the files of the game, but a current Java only looks among its
 * own. The source has to stay as it is to match the original, so this changes the calls
 * in the class files of the port instead.
 *
 * Usage: java RedirectResources.java CLASS_FILE...
 */
public class RedirectResources {
    /** How many calls the source has; anything else means that some were missed. */
    static final int EXPECTED = 6;

    static int replaced;

    public static void main(String[] args) throws Exception {
        ClassFile classFile = ClassFile.of();
        ClassDesc input = ClassDesc.of("java.io.InputStream");
        MethodTypeDesc type = MethodTypeDesc.of(input, ConstantDescs.CD_Class, ConstantDescs.CD_String);
        ClassTransform transform = ClassTransform.transformingMethodBodies((code, element) -> {
            if (element instanceof InvokeInstruction call && call.owner().asInternalName().equals("java/lang/Class")
                    && call.name().equalsString("getResourceAsStream")) {
                code.invokestatic(ClassDesc.of("port.Resources"), "open", type);
                replaced++;
            } else {
                code.with(element);
            }
        });
        for (String name : args) {
            Path file = Path.of(name);
            Files.write(file, classFile.transformClass(classFile.parse(file), transform));
        }
        if (replaced != EXPECTED) {
            System.err.println("Expected " + EXPECTED + " calls of getResourceAsStream, but found " + replaced);
            System.exit(1);
        }
    }
}
