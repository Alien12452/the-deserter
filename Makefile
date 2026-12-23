# Target: version 1.7.3. Put the jar in orig/ under any name; its contents are checked
# against orig/SHA256SUMS. The compiler and API jars go in toolchain/, see docs/pipeline.md.

T    := toolchain
LIBS := $(T)/cldcapi11.jar $(T)/midpapi20.jar $(T)/mmapi.jar

empty :=
space := $(empty) $(empty)

# Without --limit-modules, java would run its own built-in javac instead of 1.4.2.
JAVAC := java --limit-modules java.base -cp $(T)/tools.jar com.sun.tools.javac.Main \
         -g -target 1.1 -source 1.3 -bootclasspath $(subst $(space),:,$(LIBS))

.PHONY: all clean
all:
	cd $(T) && sha256sum --quiet -c SHA256SUMS
	rm -rf build
	mkdir -p build/stubs build/javac build/classes
	$(JAVAC) -d build/stubs $(wildcard stubs/*.java)
	$(JAVAC) -classpath build/stubs -d build/javac $(wildcard src/*.java)
	python3 tools/postprocess.py build/javac mappings build/classes --lib $(LIBS) --stubs build/stubs
	python3 tools/package.py orig/*.jar orig/SHA256SUMS build/classes build/deserted.jar

clean:
	rm -rf build
