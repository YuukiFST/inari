import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile.OptionalIndexedSection;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Rewrites a DEX with some of its strings replaced. Texts, class names and member names all come from one string table,
 * so a rename there reaches every reference; the writer then sorts the tables again.
 *
 * Usage: java -cp <dexlib2 and guava> RenameStrings.java in.dex out.dex map.txt    (each line: old and new text, in Base64)
 */
public class RenameStrings {
    public static void main(String[] args) throws Exception {
        Map<String, String> names = new HashMap<>();
        for (String line : Files.readAllLines(Path.of(args[2]), StandardCharsets.UTF_8)) {
            String[] pair = line.split(" ", 2);
            names.put(plain(pair[0]), plain(pair[1]));
        }
        byte[] dex = Files.readAllBytes(Path.of(args[0]));
        // The API level sets which opcodes are read: 039 DEX files belong to Android 9 (28).
        DexBackedDexFile renamed = new DexBackedDexFile(Opcodes.forDexVersion(Integer.parseInt(new String(dex, 4, 3, StandardCharsets.US_ASCII))), dex) {
            private OptionalIndexedSection<String> strings;

            @Override
            public OptionalIndexedSection<String> getStringSection() {
                if (strings == null) strings = rename(super.getStringSection(), names);
                return strings;
            }
        };
        File out = new File(args[1]);
        DexPool.writeTo(new FileDataStore(out), renamed);
        System.out.println(out.getName() + " " + dex.length + " -> " + out.length());
    }

    private static OptionalIndexedSection<String> rename(OptionalIndexedSection<String> source, Map<String, String> names) {
        return new OptionalIndexedSection<>() {
            @Override
            public String get(int index) {
                String text = source.get(index);
                return names.getOrDefault(text, text);
            }

            @Override
            public String getOptional(int index) {
                return index == -1 ? null : get(index);
            }

            @Override
            public int size() {
                return source.size();
            }

            @Override
            public int getOffset(int index) {
                return source.getOffset(index);
            }
        };
    }

    private static String plain(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }
}
