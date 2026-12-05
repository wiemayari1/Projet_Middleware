package tn.isi.banque.test;

import tn.isi.banque.service.BankService;
import java.rmi.RemoteException;
import java.util.concurrent.atomic.AtomicReference;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/** Exécute les scénarios T01 à T12 de tests/scenarios.md + trois tests de concurrence (TC1 à TC3). */
public class BankTest {
    static int ok = 0, ko = 0;

    interface Action { void run() throws Exception; }

    static void attendSucces(String id, String desc, Action a) {
        try { a.run(); System.out.println("[OK] " + id + " " + desc); ok++; }
        catch (Exception e) { System.out.println("[KO] " + id + " " + desc + " -> " + e); ko++; }
    }
    static void attendRefus(String id, String desc, Action a) {
        try { a.run(); System.out.println("[KO] " + id + " " + desc + " -> aucun refus"); ko++; }
        catch (RemoteException e) {
            String m = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
            System.out.println("[OK] " + id + " " + desc + " (refus : " + m + ")"); ok++;
        }
        catch (Exception e) { System.out.println("[KO] " + id + " " + desc + " -> " + e); ko++; }
    }
    static void verifie(boolean cond, String msg) { if (!cond) throw new RuntimeException(msg); }

    public static void main(String[] args) throws Exception {
        Registry registry = LocateRegistry.getRegistry("localhost", 1099);
        final BankService b = (BankService) registry.lookup("BankService");
        // Etat attendu au départ : C001 = 1000, C002 = 500 (serveur fraîchement démarré)

        attendSucces("T01", "Créer C003/Mariem/250", () -> b.createAccount("C003", "Mariem", 250));
        attendRefus("T02", "Créer un doublon C001", () -> b.createAccount("C001", "X", 10));
        attendSucces("T03", "Rechercher C001", () -> verifie(b.findAccount("C001").getOwner().equals("Ali"), "titulaire"));
        attendRefus("T04", "Rechercher C999", () -> b.findAccount("C999"));
        attendSucces("T05", "Solde C001 = 1000", () -> verifie(b.getBalance("C001") == 1000.0, "solde"));
        attendSucces("T06", "Dépôt 100 sur C001 -> 1100", () -> { b.deposit("C001", 100); verifie(b.getBalance("C001") == 1100.0, "solde"); });
        attendRefus("T07", "Dépôt nul", () -> b.deposit("C001", 0));
        attendSucces("T08", "Retrait 200 sur C001 -> 900", () -> { b.withdraw("C001", 200); verifie(b.getBalance("C001") == 900.0, "solde"); });
        attendRefus("T09", "Retrait excessif C002 (900)", () -> b.withdraw("C002", 900));
        attendSucces("T10", "Virement 100 C001->C002", () -> {
            b.transfer("C001", "C002", 100);
            verifie(b.getBalance("C001") == 800.0 && b.getBalance("C002") == 600.0, "soldes");
        });
        attendRefus("T11", "Virement montant négatif", () -> b.transfer("C001", "C002", -10));
        attendRefus("T12", "Virement vers compte absent", () -> b.transfer("C001", "C999", 10));
        System.out.println("[--] T13 (saisie non numérique) : à tester à la main dans le client.");

        // Test de concurrence : 10 threads x 100 dépôts de 1 sur C003 (250 au départ)
        attendSucces("TC1", "Concurrence : 1000 dépôts simultanés", () -> {
            Thread[] ts = new Thread[10];
            AtomicReference<Throwable> erreur = new AtomicReference<>();
            for (int i = 0; i < ts.length; i++) {
                ts[i] = new Thread(() -> {
                    try { for (int j = 0; j < 100; j++) b.deposit("C003", 1); }
                    catch (Throwable e) { erreur.compareAndSet(null, e); }
                });
                ts[i].start();
            }
            for (Thread t : ts) t.join();
            if (erreur.get() != null) throw new RuntimeException("Échec dans un client concurrent", erreur.get());
            verifie(b.getBalance("C003") == 1250.0, "solde attendu 1250, obtenu " + b.getBalance("C003"));
        });

        // TC2 : virements croisés simultanés C001<->C002 (10 threads x 50 virements de 1) -> total conservé
        attendSucces("TC2", "Concurrence : 500 virements croisés, total conservé", () -> {
            final double avant = b.getBalance("C001") + b.getBalance("C002");
            Thread[] ts = new Thread[10];
            AtomicReference<Throwable> erreur = new AtomicReference<>();
            for (int i = 0; i < ts.length; i++) {
                final boolean sens = (i % 2 == 0);
                ts[i] = new Thread(() -> {
                    try { for (int j = 0; j < 50; j++) {
                        if (sens) b.transfer("C001", "C002", 1); else b.transfer("C002", "C001", 1);
                    } }
                    catch (Throwable e) { erreur.compareAndSet(null, e); }
                });
                ts[i].start();
            }
            for (Thread t : ts) t.join();
            if (erreur.get() != null) throw new RuntimeException("Échec dans un client concurrent", erreur.get());
            double apres = b.getBalance("C001") + b.getBalance("C002");
            verifie(apres == avant, "total avant " + avant + ", après " + apres);
        });

        // TC3 : virement de tout le solde en même temps qu'un retrait direct sur la référence du compte
        // -> le solde de la source ne doit jamais devenir négatif (100 essais)
        attendSucces("TC3", "Concurrence : virement + retrait direct, solde jamais négatif", () -> {
            for (int i = 0; i < 100; i++) {
                final String src = "S" + i, dst = "D" + i;
                final tn.isi.banque.model.BankAccountRemote s = b.createAccount(src, "Test", 100);
                b.createAccount(dst, "Test", 0);
                Thread t1 = new Thread(() -> {
                    try { b.transfer(src, dst, 100); } catch (Exception e) { /* refus possible */ }
                });
                Thread t2 = new Thread(() -> {
                    try { s.withdraw(100); } catch (Exception e) { /* refus possible */ }
                });
                t1.start();
                t2.start();
                t1.join();
                t2.join();
                double soldeSrc = b.getBalance(src), soldeDst = b.getBalance(dst);
                verifie(soldeSrc == 0.0, "source : solde " + soldeSrc);
                verifie(soldeDst == 0.0 || soldeDst == 100.0, "destination : solde " + soldeDst);
            }
        });

        System.out.println("\nRésultat : " + ok + " OK, " + ko + " KO");
        System.exit(ko == 0 ? 0 : 1);
    }
}