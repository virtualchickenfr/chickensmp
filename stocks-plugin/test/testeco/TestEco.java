import java.util.*;
import net.milkbowl.vault.economy.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.plugin.*;
import org.bukkit.plugin.java.JavaPlugin;
/** Economy with real balances for the tests: /teco <name|uuid> [set] */
public class TestEco extends JavaPlugin {
    final Map<UUID, Double> bal = new HashMap<>();
    double get(OfflinePlayer p) { return bal.getOrDefault(p.getUniqueId(), 0d); }
    EconomyResponse add(OfflinePlayer p, double d) {
        double n = get(p) + d; boolean ok = n >= 0; if (ok) bal.put(p.getUniqueId(), n);
        return new EconomyResponse(d, get(p), ok ? EconomyResponse.ResponseType.SUCCESS : EconomyResponse.ResponseType.FAILURE, "");
    }
    public void onLoad() {
        Object eco = java.lang.reflect.Proxy.newProxyInstance(Economy.class.getClassLoader(), new Class<?>[] {Economy.class}, (o, m, a) -> switch (m.getName()) {
            case "isEnabled" -> true;
            case "getName", "toString" -> "TestEco";
            case "hashCode" -> 7;
            case "equals" -> o == a[0];
            case "getBalance" -> get((OfflinePlayer) a[0]);
            case "has" -> get((OfflinePlayer) a[0]) >= (double) a[a.length - 1];
            case "withdrawPlayer" -> add((OfflinePlayer) a[0], -(double) a[a.length - 1]);
            case "depositPlayer" -> add((OfflinePlayer) a[0], (double) a[a.length - 1]);
            default -> m.getReturnType() == boolean.class ? (Object) true : m.getReturnType() == int.class ? (Object) 2 : null;
        });
        Bukkit.getServicesManager().register(Economy.class, (Economy) eco, this, ServicePriority.Highest);
    }
    public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
        OfflinePlayer p = a[0].length() == 36 ? Bukkit.getOfflinePlayer(UUID.fromString(a[0])) : Bukkit.getOfflinePlayer(a[0]);
        if (a.length > 1) bal.put(p.getUniqueId(), Double.parseDouble(a[1]));
        s.sendMessage("ECO " + a[0] + " " + String.format(Locale.US, "%.2f", get(p)));
        return true;
    }
}
