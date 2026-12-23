// Shows memory layout, exports, relocation counts, who references chosen strings, and the export code.
// Usage (headless postScript args): <output-file> <file-containing-regex>
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Data;
import ghidra.program.model.listing.Function;
import ghidra.program.model.listing.Instruction;
import ghidra.program.model.mem.MemoryBlock;
import ghidra.program.model.reloc.Relocation;
import ghidra.program.model.symbol.Reference;
import ghidra.program.model.symbol.Symbol;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

public class ProbeStub extends GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        Pattern wanted = Pattern.compile(Files.readString(Path.of(args[1])).trim());
        try (PrintWriter out = new PrintWriter(args[0], "UTF-8")) {
            for (MemoryBlock b : currentProgram.getMemory().getBlocks()) {
                out.println("BLOCK " + b.getName() + " " + b.getStart() + "-" + b.getEnd()
                    + (b.isExecute() ? " X" : ""));
            }
            Map<String, Integer> relocs = new TreeMap<>();
            Iterator<Relocation> it = currentProgram.getRelocationTable().getRelocations();
            while (it.hasNext()) {
                Relocation r = it.next();
                relocs.merge(r.getType() + "/" + r.getStatus(), 1, Integer::sum);
            }
            out.println("RELOCS " + relocs);
            for (Data data : currentProgram.getListing().getDefinedData(true)) {
                if (data.hasStringValue() && wanted.matcher(String.valueOf(data.getValue())).find()) {
                    for (Reference ref : getReferencesTo(data.getAddress())) {
                        Address from = ref.getFromAddress();
                        MemoryBlock b = currentProgram.getMemory().getBlock(from);
                        Instruction ins = getInstructionAt(from);
                        out.println("REF " + data.getValue() + " <- " + from + " in "
                            + (b == null ? "?" : b.getName()) + " func=" + getFunctionContaining(from) + " ins=" + ins);
                    }
                }
            }
            DecompInterface decompiler = new DecompInterface();
            decompiler.openProgram(currentProgram);
            for (Symbol s : currentProgram.getSymbolTable().getAllSymbols(false)) {
                if (!s.isExternalEntryPoint()) {
                    continue;
                }
                Function f = getFunctionAt(s.getAddress());
                out.println("EXPORT " + s.getName() + " @ " + s.getAddress());
                if (f != null && (s.getName().startsWith("Java_") || s.getName().equals("JNI_OnLoad"))) {
                    out.println(decompiler.decompileFunction(f, 120, monitor).getDecompiledFunction().getC());
                }
            }
        }
    }
}
