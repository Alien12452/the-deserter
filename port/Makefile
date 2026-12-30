# The desktop port. It compiles ../src for each version in VERSIONS, together with the
# phone classes in src/. See README.md. Needs JDK 25 and Python; the original toolchain
# is not involved.

JAR := build/deserter-port.jar

# The versions that the port can play; src/port/Version.java has the same list.
VERSIONS := 1.7.3 1.3.1 1.1.8

# The one that "make run" starts.
VERSION := 1.7.3

SUMS := $(VERSIONS:%=../orig/SHA256SUMS-%)

.PHONY: all run clean
all: $(JAR)

$(JAR): $(shell find src tools ../src -name '*.java') $(SUMS) ../tools/preprocess.py Makefile
	rm -rf build
	mkdir -p build/classes
	javac -nowarn -Xlint:none -encoding UTF-8 -d build/classes $(shell find src -name '*.java')
	set -e; for v in $(VERSIONS); do \
	    game=build/classes/games/$$v; \
	    python3 ../tools/preprocess.py $$v ../src build/src/$$v; \
	    javac -nowarn -Xlint:none -encoding UTF-8 -cp build/classes -d $$game build/src/$$v/*.java; \
	    java tools/AdaptGame.java $$game/*.class; \
	    cp ../orig/SHA256SUMS-$$v $$game/SHA256SUMS; \
	done
	jar --create --file $@ --main-class port.Main -C build/classes .

run: $(JAR)
	java -jar $(JAR) "$$(python3 ../tools/findjar.py ../orig ../orig/SHA256SUMS-$(VERSION))"

clean:
	rm -rf build
