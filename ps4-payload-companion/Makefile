# NoorOS PS4 Companion — Makefile
# Builds src/main.c -> build/nooros_companion.elf -> build/nooros_companion.bin
#
# IMPORTANT:
#   - Do NOT invent kernel offsets or fake GoldHEN patches here.
#   - To produce a real PS4-runnable payload binary, point PS4_PAYLOAD_SDK
#     (ps4-payload-dev/sdk) OR OO_PS4_TOOLCHAIN (OpenOrbis-PS4-Toolchain)
#     to your installed SDK release directory.

TARGET   := nooros_companion
BUILD    := build
SRC      := src/main.c
ELF      := $(BUILD)/$(TARGET).elf
BIN      := $(BUILD)/$(TARGET).bin

.PHONY: all clean check-size

all: $(BIN) check-size

# ---------------------------------------------------------------------------
# Option A: Modern ps4-payload-dev/sdk (John Törnblom, Clang/LLD 18+)
#   Example: export PS4_PAYLOAD_SDK=/opt/ps4-payload-sdk
#   Adjust compiler wrapper/flags to match your exact installed SDK tag.
# ---------------------------------------------------------------------------
ifdef PS4_PAYLOAD_SDK
CC      := $(PS4_PAYLOAD_SDK)/bin/prospero-clang
OBJCOPY := llvm-objcopy
CFLAGS  := -Wall -Wextra -O2 -fPIE -I$(PS4_PAYLOAD_SDK)/include
LDFLAGS := -L$(PS4_PAYLOAD_SDK)/lib
MODE    := ps4-payload-sdk

# NOTE: ps4-payload-dev/sdk typically ships Makefile templates for .elf payloads
# (for elfldr on port 9021). Verify whether your loader accepts raw .bin or .elf
# before sending to GoldHEN PayLoader (9090).

$(ELF): $(SRC)
	@mkdir -p $(BUILD)
	$(CC) $(CFLAGS) $< -o $@ $(LDFLAGS)

# ---------------------------------------------------------------------------
# Option B: OpenOrbis/OpenOrbis-PS4-Toolchain
#   Example: export OO_PS4_TOOLCHAIN=/opt/OpenOrbis/PS4Toolchain
#   Hook your exact OpenOrbis release flags / linker script (link.x) below.
# ---------------------------------------------------------------------------
else ifdef OO_PS4_TOOLCHAIN
CC      := clang
LD      := ld.lld
OBJCOPY := llvm-objcopy
CFLAGS  := -Wall -Wextra -O2 --target=x86_64-pc-freebsd12-elf -fPIC -I$(OO_PS4_TOOLCHAIN)/include
LDFLAGS := -m elf_x86_64 -pie --script $(OO_PS4_TOOLCHAIN)/link.x -L$(OO_PS4_TOOLCHAIN)/lib
MODE    := OpenOrbis

$(ELF): $(SRC)
	@mkdir -p $(BUILD)
	$(CC) $(CFLAGS) -c $< -o $(BUILD)/main.o
	$(LD) $(LDFLAGS) $(BUILD)/main.o -o $@
	# Optional for OpenOrbis FSELF/PKG apps:
	# $(OO_PS4_TOOLCHAIN)/bin/linux/create-fself -in=$@ --out=$(BUILD)/eboot.bin

# ---------------------------------------------------------------------------
# Fallback: Host POSIX smoke-test build (for initial GitHub Actions validation)
#   WARNING: This output verifies C syntax, ELF/BIN pipeline & artifact size.
#   Set PS4_PAYLOAD_SDK or OO_PS4_TOOLCHAIN before running on a real PS4 Slim!
# ---------------------------------------------------------------------------
else
CC      := gcc
OBJCOPY := objcopy
CFLAGS  := -Wall -Wextra -O2
LDFLAGS :=
MODE    := smoke-test-host

$(ELF): $(SRC)
	@mkdir -p $(BUILD)
	@echo "[WARN] Neither PS4_PAYLOAD_SDK nor OO_PS4_TOOLCHAIN is set."
	@echo "[WARN] Building host smoke-test ELF/BIN only — DO NOT flash to PS4 until linked with a real PS4 SDK."
	$(CC) $(CFLAGS) $< -o $@ $(LDFLAGS)
endif

$(BIN): $(ELF)
	@mkdir -p $(BUILD)
	$(OBJCOPY) -O binary $< $@
	@echo "[OK] Built $(ELF) and $(BIN) using mode: $(MODE)"

check-size: $(BIN)
	@test -s $(BIN) || (echo "[ERROR] $(BIN) is missing or empty!" && exit 1)
	@echo "[SIZE] $(ELF): $$(wc -c < $(ELF)) bytes"
	@echo "[SIZE] $(BIN): $$(wc -c < $(BIN)) bytes"

clean:
	rm -rf $(BUILD)
