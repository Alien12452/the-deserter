# Builds every version, or one of them with "make 1.7.3". Put the jars in orig/ under any
# name; they are found by their contents, which are listed in orig/SHA256SUMS-<version>.
# The compiler and API jars go in toolchain/, see docs/pipeline.md.

VERSIONS := 1.7.3 1.3.1 1.1.8 1.1.5 1.1.8-128x128

# Classes that are not decompiled yet. The source must have them for the others to
# compile, but the comparison and the packaged jar use the original ones.
UNFINISHED_1.1.8-128x128 :=

T    := toolchain
LIBS := $(T)/cldcapi11.jar $(T)/midpapi20.jar $(T)/mmapi.jar

empty :=
space := $(empty) $(empty)

# Without --limit-modules, java would run its own built-in javac instead of 1.4.2.
JAVAC := java --limit-modules java.base -cp $(T)/tools.jar com.sun.tools.javac.Main \
         -g -target 1.1 -source 1.3
BOOT  := $(subst $(space),:,$(LIBS))

# API classes that differ from those in the jars; they come first when compiling.
API_1.3.1 := api/1.3.1/javax/microedition/lcdui/Canvas.java
API_1.1.8 := $(API_1.3.1)
API_1.1.8-128x128 := $(API_1.3.1)

.PHONY: all clean toolchain-check $(VERSIONS)
all: $(VERSIONS)

toolchain-check:
	cd $(T) && sha256sum --quiet -c SHA256SUMS

$(VERSIONS): toolchain-check
	@echo "Version $@"
	mkdir -p build/$@/api build/$@/javac build/$@/classes
	python3 tools/preprocess.py $@ src build/$@/src
	$(if $(API_$@),$(JAVAC) -bootclasspath $(BOOT) -d build/$@/api $(API_$@))
	$(JAVAC) -bootclasspath build/$@/api:$(BOOT) -d build/$@/javac build/$@/src/*.java
	python3 tools/postprocess.py build/$@/javac mappings/$@ build/$@/classes --lib $(LIBS)
	python3 tools/package.py orig orig/SHA256SUMS-$@ build/$@/classes build/$@/deserted.jar \
	    --unfinished $(UNFINISHED_$@)

clean:
	rm -rf build
