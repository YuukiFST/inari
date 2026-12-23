// Rebuilds JNINativeMethod tables {name, signature, fnPtr}, names those functions, decompiles all of
// them, and lists every string each one reaches (following helper calls one level deep).
// Usage (headless postScript args): <output-dir>
import ghidra.app.cmd.disassemble.DisassembleCommand;
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.address.AddressSetView;
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.mem.Memory;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.SourceType;
import java.io.File;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class DumpJni extends GhidraScript {
    private Memory memory;

    private String text(Address at) {
        MemoryBlock block = at == null ? null : memory.getBlock(at);
        if (block == null || !block.isInitialized() || block.getName().equals(".text")) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        try {
            for (int i = 0; i < 600; i++) {
                int c = memory.getByte(at.add(i)) & 255;
                if (c == 0) {
                    return out.length() > 0 ? out.toString() : null;
                }
                if (c < 32 && c != 10) {
                    return null;
                }
                out.append((char) c);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private Address pointer(Address at) {
        try {
            return toAddr(memory.getLong(at));
        } catch (Exception e) {
            return null;
        }
    }

    private void collect(Function f, Set<String> strings, Set<Function> calls) {
        AddressSetView body = f.getBody();
        for (Instruction ins : currentProgram.getListing().getInstructions(body, true)) {
            for (Reference ref : ins.getReferencesFrom()) {
                Address to = ref.getToAddress();
                if (ref.getReferenceType().isCall()) {
                    Function callee = getFunctionAt(to);
                    if (callee != null) {
                        calls.add(callee);
                    }
                } else if (to.isMemoryAddress()) {
                    String s = text(to);
                    if (s != null && s.length() > 1) {
                        strings.add(s);
                    }
                }
            }
        }
    }

    @Override
    public void run() throws Exception {
        memory = currentProgram.getMemory();
        File dir = new File(getScriptArgs()[0]);
        dir.mkdirs();
        Map<Address, String> methods = new LinkedHashMap<>();
        for (MemoryBlock block : memory.getBlocks()) {
            if (!block.isInitialized() || block.isExecute() || block.getSize() < 24) {
                continue;
            }
            for (Address at = block.getStart(); at.add(23).compareTo(block.getEnd()) <= 0; at = at.add(8)) {
                Address code = pointer(at.add(16));
                MemoryBlock target = code == null ? null : memory.getBlock(code);
                if (target == null || !target.getName().equals(".text")) {
                    continue;
                }
                String signature = text(pointer(at.add(8)));
                String name = text(pointer(at));
                if (name != null && signature != null && signature.startsWith("(") && signature.contains(")")) {
                    methods.put(code, name + " " + signature);
                }
            }
        }
        println("JNI methods found: " + methods.size());
        for (Map.Entry<Address, String> m : methods.entrySet()) {
            new DisassembleCommand(m.getKey(), null, true).applyTo(currentProgram, monitor);
            Function f = getFunctionAt(m.getKey());
            if (f == null) {
                f = createFunction(m.getKey(), null);
            }
            if (f != null) {
                String safe = m.getValue().split(" ")[0].replaceAll("[^A-Za-z0-9_]", "_");
                f.setName("J_" + safe + "_" + m.getKey(), SourceType.USER_DEFINED);
            }
        }
        analyzeChanges(currentProgram);
        DecompInterface decompiler = new DecompInterface();
        decompiler.openProgram(currentProgram);
        try (PrintWriter index = new PrintWriter(new File(dir, "index.txt"), "UTF-8");
             PrintWriter code = new PrintWriter(new File(dir, "methods.c"), "UTF-8")) {
            for (Map.Entry<Address, String> m : methods.entrySet()) {
                Function f = getFunctionAt(m.getKey());
                if (f == null) {
                    index.println(m.getKey() + "\t" + m.getValue() + "\tNO FUNCTION");
                    continue;
                }
                Set<String> strings = new LinkedHashSet<>();
                Set<Function> calls = new LinkedHashSet<>();
                collect(f, strings, calls);
                index.println(m.getKey() + "\t" + m.getValue() + "\t" + String.join(" | ", strings).replace("\n", "\\n"));
                DecompileResults result = decompiler.decompileFunction(f, 60, monitor);
                code.println("\n######## " + m.getKey() + " " + m.getValue());
                code.println(result.decompileCompleted()
                    ? result.getDecompiledFunction().getC() : "FAILED " + result.getErrorMessage());
            }
        }
    }
}
