# The desktop port. It compiles ../src as it is, together with the phone classes in src/.
# See README.md. Needs JDK 25; the original toolchain is not involved.

JAR := build/deserter-port.jar

.PHONY: all run clean
all: $(JAR)

$(JAR): $(shell find src tools ../src -name '*.java') Makefile
	rm -rf build
	mkdir -p build/classes
	javac -nowarn -Xlint:none -encoding UTF-8 -d build/classes $(shell find src ../src -name '*.java')
	java tools/RedirectResources.java build/classes/DeserterMidlet.class build/classes/AnimatedSprite.class
	jar --create --file $@ --main-class port.Main -C build/classes .

run: $(JAR)
	java -jar $(JAR) "$$(python3 ../tools/findjar.py ../orig ../orig/SHA256SUMS-1.7.3)"

clean:
	rm -rf build
