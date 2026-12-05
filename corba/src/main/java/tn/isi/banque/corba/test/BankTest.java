package tn.isi.banque.corba.test;

import Banque.BanqueErreur;
import java.util.concurrent.atomic.AtomicReference;
import Banque.BankService;
import Banque.BankServiceHelper;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;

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
        catch (BanqueErreur e) { System.out.println("[OK] " + id + " " + desc + " (refus : " + e.message + ")"); ok++; }
        catch (Exception e) { System.out.println("[KO] " + id + " " + desc + " -> " + e); ko++; }
    }
    static void verifie(boolean cond, String msg) { if (!cond) throw new RuntimeException(msg); }

    public static void main(String[] args) throws Exception {
        ORB orb = ORB.init(args, null);
        NamingContextExt naming = NamingContextExtHelper.narrow(orb.resolve_initial_references("NameService"));
        final BankService b = BankServiceHelper.narrow(naming.resolve_str("BankService"));
        // Etat attendu au départ : C001 = 1000, C002 = 500 (serveur fraîchement démarré)

        attendSucces("T01", "Créer C003/Mariem/250", () -> b.creerCompte("C003", "Mariem", 250));
        attendRefus("T02", "Créer un doublon C001", () -> b.creerCompte("C001", "X", 10));
        attendSucces("T03", "Rechercher C001", () -> verifie(b.rechercherCompte("C001").titulaire().equals("Ali"), "titulaire"));
        attendRefus("T04", "Rechercher C999", () -> b.rechercherCompte("C999"));
        attendSucces("T05", "Solde C001 = 1000", () -> verifie(b.consulterSolde("C001") == 1000.0, "solde"));
        attendSucces("T06", "Dépôt 100 sur C001 -> 1100", () -> { b.deposer("C001", 100); verifie(b.consulterSolde("C001") == 1100.0, "solde"); });
        attendRefus("T07", "Dépôt nul", () -> b.deposer("C001", 0));
        attendSucces("T08", "Retrait 200 sur C001 -> 900", () -> { b.retirer("C001", 200); verifie(b.consulterSolde("C001") == 900.0, "solde"); });
        attendRefus("T09", "Retrait excessif C002 (900)", () -> b.retirer("C002", 900));
        attendSucces("T10", "Virement 100 C001->C002", () -> {
            b.virer("C001", "C002", 100);
            verifie(b.consulterSolde("C001") == 800.0 && b.consulterSolde("C002") == 600.0, "soldes");
        });
        attendRefus("T11", "Virement montant négatif", () -> b.virer("C001", "C002", -10));
        attendRefus("T12", "Virement vers compte absent", () -> b.virer("C001", "C999", 10));
        System.out.println("[--] T13 (saisie non numérique) : à tester à la main dans le client.");

        // Test de concurrence : 10 threads x 100 dépôts de 1 sur C003 (250 au départ)
        attendSucces("TC1", "Concurrence : 1000 dépôts simultanés", () -> {
            Thread[] ts = new Thread[10];
            AtomicReference<Throwable> erreur = new AtomicReference<>();
            for (int i = 0; i < ts.length; i++) {
                ts[i] = new Thread(() -> {
                    try { for (int j = 0; j < 100; j++) b.deposer("C003", 1); }
                    catch (Throwable e) { erreur.compareAndSet(null, e); }
                });
                ts[i].start();
            }
            for (Thread t : ts) t.join();
            if (erreur.get() != null) throw new RuntimeException("Échec dans un client concurrent", erreur.get());
            verifie(b.consulterSolde("C003") == 1250.0, "solde attendu 1250, obtenu " + b.consulterSolde("C003"));
        });

        // TC2 : virements croisés simultanés C001<->C002 (10 threads x 50 virements de 1) -> total conservé
        attendSucces("TC2", "Concurrence : 500 virements croisés, total conservé", () -> {
            final double avant = b.consulterSolde("C001") + b.consulterSolde("C002");
            Thread[] ts = new Thread[10];
            AtomicReference<Throwable> erreur = new AtomicReference<>();
            for (int i = 0; i < ts.length; i++) {
                final boolean sens = (i % 2 == 0);
                ts[i] = new Thread(() -> {
                    try { for (int j = 0; j < 50; j++) {
                        if (sens) b.virer("C001", "C002", 1); else b.virer("C002", "C001", 1);
                    } }
                    catch (Throwable e) { erreur.compareAndSet(null, e); }
                });
                ts[i].start();
            }
            for (Thread t : ts) t.join();
            if (erreur.get() != null) throw new RuntimeException("Échec dans un client concurrent", erreur.get());
            double apres = b.consulterSolde("C001") + b.consulterSolde("C002");
            verifie(apres == avant, "total avant " + avant + ", après " + apres);
        });

        // TC3 : virement de tout le solde en même temps qu'un retrait direct sur la référence du compte
        // -> le solde de la source ne doit jamais devenir négatif (100 essais)
        attendSucces("TC3", "Concurrence : virement + retrait direct, solde jamais négatif", () -> {
            for (int i = 0; i < 100; i++) {
                final String src = "S" + i, dst = "D" + i;
                final Banque.Compte s = b.creerCompte(src, "Test", 100);
                b.creerCompte(dst, "Test", 0);
                Thread t1 = new Thread(() -> {
                    try { b.virer(src, dst, 100); } catch (Exception e) { /* refus possible */ }
                });
                Thread t2 = new Thread(() -> {
                    try { s.retirer(100); } catch (Exception e) { /* refus possible */ }
                });
                t1.start();
                t2.start();
                t1.join();
                t2.join();
                double soldeSrc = b.consulterSolde(src), soldeDst = b.consulterSolde(dst);
                verifie(soldeSrc == 0.0, "source : solde " + soldeSrc);
                verifie(soldeDst == 0.0 || soldeDst == 100.0, "destination : solde " + soldeDst);
            }
        });

        System.out.println("\nRésultat : " + ok + " OK, " + ko + " KO");
        System.exit(ko == 0 ? 0 : 1);
    }
}