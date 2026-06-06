SRC = src
OUT = out
MAIN = Main

.PHONY: all compile run demo clean

all: compile

compile:
	@mkdir -p $(OUT)
	javac -encoding UTF-8 -d $(OUT) $(SRC)/*.java

run: compile
	java -cp $(OUT) $(MAIN)

demo: compile
	java -cp $(OUT) $(MAIN) demo

clean:
	rm -rf $(OUT) filesystem.dat filesystem.dat.journal
