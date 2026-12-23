# Target: version 1.7.3. Put the jar in orig/ under any name; its contents are checked
# against orig/SHA256SUMS.

# Any javac works for the classes done so far. The larger ones will need a
# period compiler, e.g.
#   make JAVAC="java -cp /path/to/jdk1.4.2/lib/tools.jar com.sun.tools.javac.Main" \
#        JAVACFLAGS="-g -target 1.1 -bootclasspath cldcapi11.jar:midpapi20.jar:mmapi.jar"
JAVAC      ?= java -m jdk.compiler/com.sun.tools.javac.Main
JAVACFLAGS ?= -g -source 8 -target 8 -Xlint:-options

.PHONY: all clean
all:
	rm -rf build/javac build/classes
	mkdir -p build/javac build/classes
	$(JAVAC) $(JAVACFLAGS) -d build/javac $(wildcard src/*.java)
	python3 tools/postprocess.py build/javac mappings build/classes
	python3 tools/package.py orig/*.jar orig/SHA256SUMS build/classes build/deserted.jar

clean:
	rm -rf build
