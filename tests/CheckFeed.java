package pl.calisil.panel;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;

/** Android runtime check with a GitHub API response captured by the tester. */
final class CheckFeed {
    public static void main(String[] args) throws Exception {
        JSONArray releases=new JSONArray(new String(Files.readAllBytes(Paths.get(args[0])),StandardCharsets.UTF_8));
        String stable=Updates.select(releases,false), beta=Updates.select(releases,true);
        System.out.println("stable="+stable+" / beta="+beta);
        if(!args[1].equals(stable) || !args[2].equals(beta)) throw new AssertionError("Unexpected release");
    }
}
