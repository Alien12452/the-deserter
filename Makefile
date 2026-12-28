# Builds every version, or one of them with "make 1.7.3". Put the jars in orig/ under any
# name; they are found by their contents, which are listed in orig/SHA256SUMS-<version>.
# The compiler and API jars go in toolchain/, see docs/pipeline.md.

# "make PIPELINE=original" runs the original RetroGuard, ProGuard and preverify.
# "simulated" imitates everything after the compiler.
PIPELINE := simulated

VERSIONS := 1.7.3 1.3.1 1.1.8 1.1.5 1.1.8-128x128 1.1.3-132x176 1.1.3-128x128 1.1.3-nokia 1.1.5-176x182

# Classes that are not decompiled yet. The source must have them for the others to
# compile, but the comparison and the packaged jar use the original ones.
UNFINISHED_1.1.5-176x182 :=

T    := toolchain
LIBS := $(T)/cldcapi11.jar $(T)/midpapi20.jar $(T)/mmapi.jar

ifeq ($(PIPELINE),simulated)
BUILD    := build
SUMS     := SHA256SUMS
REAL     :=
else ifeq ($(PIPELINE),original)
BUILD    := build/original
SUMS     := SHA256SUMS SHA256SUMS-original
REAL     := --retroguard $(T)/retroguard.jar --proguard $(T)/proguard.jar --preverify $(T)/preverify
else
$(error PIPELINE must be simulated or original)
endif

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
API_1.1.3-128x128 := $(API_1.3.1)
API_1.1.3-nokia   := $(API_1.3.1) $(wildcard api/nokia/com/nokia/mid/*/*.java)

# API packages that are in none of the jars; the tools after the compiler need them too.
PACKAGES_1.1.3-nokia := com

.PHONY: all clean toolchain-check $(VERSIONS)
all: $(VERSIONS)

toolchain-check:
	cd $(T) && sha256sum --quiet -c $(SUMS)

$(VERSIONS): toolchain-check
	@echo "Version $@, $(PIPELINE) pipeline"
	mkdir -p $(BUILD)/$@/api $(BUILD)/$@/javac $(BUILD)/$@/classes
	python3 tools/preprocess.py $@ src $(BUILD)/$@/src
	$(if $(API_$@),$(JAVAC) -bootclasspath $(BOOT) -d $(BUILD)/$@/api $(API_$@))
	$(if $(PACKAGES_$@),cd $(BUILD)/$@/api && python3 -m zipfile -c ../api.jar $(PACKAGES_$@))
	$(JAVAC) -bootclasspath $(BUILD)/$@/api:$(BOOT) -d $(BUILD)/$@/javac $(BUILD)/$@/src/*.java
	python3 tools/postprocess.py $(BUILD)/$@/javac mappings/$@ $(BUILD)/$@/classes --lib $(LIBS) $(if $(PACKAGES_$@),$(BUILD)/$@/api.jar) $(REAL)
	python3 tools/package.py orig orig/SHA256SUMS-$@ $(BUILD)/$@/classes $(BUILD)/$@/deserted.jar \
	    --unfinished $(UNFINISHED_$@)

clean:
	rm -rf build
