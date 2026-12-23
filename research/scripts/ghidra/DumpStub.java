// Decompiles every function that references a string matching a pattern, plus JNI registration code.
// Usage (headless postScript args): <output-file> <file-containing-regex>
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Data;
import ghidra.program.model.listing.Function;
import ghidra.program.model.symbol.Reference;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;

public class DumpStub extends GhidraScript {
    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        Pattern wanted = Pattern.compile(java.nio.file.Files.readString(java.nio.file.Path.of(args[1])).trim());
        Map<Function, TreeSet<String>> hits = new LinkedHashMap<>();
        try (PrintWriter out = new PrintWriter(args[0], "UTF-8")) {
            for (Data data : currentProgram.getListing().getDefinedData(true)) {
                if (!data.hasStringValue()) {
                    continue;
                }
                String text = String.valueOf(data.getValue());
                if (!wanted.matcher(text).find()) {
                    continue;
                }
                Address at = data.getAddress();
                int count = 0;
                for (Reference ref : getReferencesTo(at)) {
                    count++;
                    Function f = getFunctionContaining(ref.getFromAddress());
                    if (f != null) {
                        hits.computeIfAbsent(f, k -> new TreeSet<>()).add(text);
                    }
                }
                out.println("STRING " + at + " refs=" + count + " " + text);
            }
            out.println("FUNCTIONS total=" + currentProgram.getFunctionManager().getFunctionCount());
            DecompInterface decompiler = new DecompInterface();
            decompiler.openProgram(currentProgram);
            for (Map.Entry<Function, TreeSet<String>> hit : hits.entrySet()) {
                Function f = hit.getKey();
                out.println("\n######## " + f.getName() + " @ " + f.getEntryPoint() + " " + hit.getValue());
                DecompileResults result = decompiler.decompileFunction(f, 120, monitor);
                out.println(result.decompileCompleted()
                    ? result.getDecompiledFunction().getC() : "FAILED " + result.getErrorMessage());
            }
        }
    }
}
