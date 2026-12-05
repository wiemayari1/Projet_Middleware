package tn.isi.banque.corba.client;

import Banque.BanqueErreur;
import Banque.BankService;
import Banque.BankServiceHelper;
import Banque.Compte;
import java.util.Scanner;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;

public class BankClient {
    public static void main(String[] args) {
        try {
            ORB orb = ORB.init(args, null);
            NamingContextExt naming = NamingContextExtHelper.narrow(
                    orb.resolve_initial_references("NameService"));
            BankService bank = BankServiceHelper.narrow(naming.resolve_str("BankService"));
            try (Scanner sc = new Scanner(System.in)) {
                int choice;
                do {
                    System.out.println("\n=== APPLICATION BANCAIRE CORBA ===");
                    System.out.println("1. Créer un compte");
                    System.out.println("2. Rechercher un compte");
                    System.out.println("3. Afficher tous les comptes");
                    System.out.println("4. Consulter un solde");
                    System.out.println("5. Déposer");
                    System.out.println("6. Retirer");
                    System.out.println("7. Effectuer un virement (service)");
                    System.out.println("8. Opération directe sur référence de compte");
                    System.out.println("0. Quitter");
                    System.out.print("Votre choix : ");
                    choice = readInt(sc);
                    try {
                        switch (choice) {
                            case 1:
                                System.out.print("Identifiant : "); String id = sc.nextLine().trim();
                                System.out.print("Titulaire : "); String owner = sc.nextLine().trim();
                                System.out.print("Solde initial : "); double initial = readDouble(sc);
                                System.out.println("Créé : " + format(bank.creerCompte(id, owner, initial))); break;
                            case 2:
                                System.out.print("Identifiant : ");
                                System.out.println(format(bank.rechercherCompte(sc.nextLine().trim()))); break;
                            case 3:
                                Compte[] comptes = bank.listerComptes();
                                if (comptes.length == 0) System.out.println("Aucun compte.");
                                else for (Compte c : comptes) System.out.println(format(c));
                                break;
                            case 4:
                                System.out.print("Identifiant : ");
                                System.out.printf("Solde : %.2f%n", bank.consulterSolde(sc.nextLine().trim())); break;
                            case 5:
                                System.out.print("Compte : "); String depId = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.deposer(depId, readDouble(sc));
                                System.out.println("Dépôt effectué."); break;
                            case 6:
                                System.out.print("Compte : "); String retId = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.retirer(retId, readDouble(sc));
                                System.out.println("Retrait effectué."); break;
                            case 7:
                                System.out.print("Compte source : "); String src = sc.nextLine().trim();
                                System.out.print("Compte destinataire : "); String dst = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.virer(src, dst, readDouble(sc));
                                System.out.println("Virement effectué."); break;
                            case 8:
                                System.out.print("Identifiant du compte : "); Compte ref = bank.rechercherCompte(sc.nextLine().trim());
                                System.out.println("1. Consulter  2. Déposer  3. Retirer"); int op = readInt(sc);
                                if (op == 1) System.out.printf("Solde : %.2f%n", ref.consulterSolde());
                                else if (op == 2) { System.out.print("Montant : "); ref.deposer(readDouble(sc)); System.out.println("Dépôt direct effectué."); }
                                else if (op == 3) { System.out.print("Montant : "); ref.retirer(readDouble(sc)); System.out.println("Retrait direct effectué."); }
                                else System.out.println("Choix invalide."); break;
                            case 0: System.out.println("Au revoir."); break;
                            default: System.out.println("Choix invalide.");
                        }
                    } catch (BanqueErreur e) {
                        System.out.println("Opération refusée : " + e.message);
                    }
                } while (choice != 0);
            }
        } catch (Exception e) {
            System.err.println("Impossible de contacter le serveur CORBA. Vérifiez qu'orbd et le serveur sont démarrés.");
            System.err.println(e);
        }
    }

    private static String format(Compte c) {
        try { return String.format("%s | %s | solde : %.2f", c.id(), c.titulaire(), c.consulterSolde()); } catch (Exception e) { return "Compte inaccessible"; }
    }
    private static int readInt(Scanner sc) {
        while (!sc.hasNextInt()) { System.out.print("Entrez un entier : "); sc.next(); }
        int n = sc.nextInt(); sc.nextLine(); return n;
    }
    private static double readDouble(Scanner sc) {
        while (!sc.hasNextDouble()) { System.out.print("Entrez un nombre : "); sc.next(); }
        double n = sc.nextDouble(); sc.nextLine(); return n;
    }
}
