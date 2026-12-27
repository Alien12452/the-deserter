# Builds every version, or one of them with "make 1.7.3". Put the jars in orig/ under any
# name; they are found by their contents, which are listed in orig/SHA256SUMS-<version>.
# The compiler and API jars go in toolchain/, see docs/pipeline.md.

VERSIONS := 1.7.3 1.3.1

# Classes that are not decompiled yet. The source must have them for the others to
# compile, but the comparison and the packaged jar use the original ones.
UNFINISHED_1.3.1 := c.class

T    := toolchain
LIBS := $(T)/cldcapi11.jar $(T)/midpapi20.jar $(T)/mmapi.jar

empty :=
space := $(empty) $(empty)

# Without --limit-modules, java would run its own built-in javac instead of 1.4.2.
JAVAC := java --limit-modules java.base -cp $(T)/tools.jar com.sun.tools.javac.Main \
         -g -target 1.1 -source 1.3 -bootclasspath $(subst $(space),:,$(LIBS))

.PHONY: all clean toolchain-check $(VERSIONS)
all: $(VERSIONS)

toolchain-check:
	cd $(T) && sha256sum --quiet -c SHA256SUMS

$(VERSIONS): toolchain-check
	@echo "Version $@"
	mkdir -p build/$@/javac build/$@/classes
	python3 tools/preprocess.py $@ src build/$@/src
	$(JAVAC) -d build/$@/javac build/$@/src/*.java
	python3 tools/postprocess.py build/$@/javac mappings/$@ build/$@/classes --lib $(LIBS)
	python3 tools/package.py orig orig/SHA256SUMS-$@ build/$@/classes build/$@/deserted.jar \
	    --unfinished $(UNFINISHED_$@)

clean:
	rm -rf build
