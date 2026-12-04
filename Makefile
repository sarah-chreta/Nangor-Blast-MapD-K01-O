# Makefile Tugas Besar IF2010 - Nangor Blast (Map D: White Glacier)

JAVAC      := javac
JAVA       := java
SRC_DIR    := src
BUILD_DIR  := build
MAIN_CLASS := nangorblast.Main
SOURCES    := $(shell find $(SRC_DIR) -name "*.java")

.PHONY: all build run test clean help

all: build

## build : kompilasi seluruh source ke folder build/
build:
	@mkdir -p $(BUILD_DIR)
	$(JAVAC) -d $(BUILD_DIR) $(SOURCES)
	@echo "Build selesai. Jalankan dengan: make run"

## run   : kompilasi lalu jalankan permainan
run: build
	@$(JAVA) -cp $(BUILD_DIR) $(MAIN_CLASS)

## test  : jalankan uji otomatis tanpa jendela
test: build
	@$(JAVAC) -cp $(BUILD_DIR) -d $(BUILD_DIR) tools/Verify.java tools/BossTest.java tools/GridCheck.java
	@echo "=== Uji integrasi ==="
	@$(JAVA) -Djava.awt.headless=true -cp $(BUILD_DIR) Verify
	@echo ""
	@echo "=== Uji siklus Boss Mantis ==="
	@$(JAVA) -Djava.awt.headless=true -cp $(BUILD_DIR) BossTest
	@echo ""
	@echo "=== Uji kecocokan grid ==="
	@$(JAVA) -Djava.awt.headless=true -cp $(BUILD_DIR) GridCheck

## clean : hapus hasil kompilasi
clean:
	@rm -rf $(BUILD_DIR)
	@echo "Folder build sudah dibersihkan."

## help  : daftar perintah
help:
	@grep -E '^## ' $(MAKEFILE_LIST) | sed 's/## //'
