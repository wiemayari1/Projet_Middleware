package tn.isi.banque.client;

import tn.isi.banque.model.BankAccountRemote;
import tn.isi.banque.service.BankService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.List;
import java.util.Scanner;

public class BankClient {
    public static void main(String[] args) {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            BankService bank = (BankService) registry.lookup("BankService");
            try (Scanner sc = new Scanner(System.in)) {
                int choice;
                do {
                    System.out.println("\n=== APPLICATION BANCAIRE RMI ===");
                    System.out.println("1. Créer un compte");
                    System.out.println("2. Rechercher un compte");
                    System.out.println("3. Afficher tous les comptes");
                    System.out.println("4. Consulter un solde");
                    System.out.println("5. Déposer");
                    System.out.println("6. Retirer");
                    System.out.println("7. Effectuer un virement (service)");
                    System.out.println("8. Opération directe sur une référence de compte");
                    System.out.println("0. Quitter");
                    System.out.print("Votre choix : ");
                    choice = readInt(sc);
                    try {
                        switch (choice) {
                            case 1:
                                System.out.print("Identifiant : "); String id = sc.nextLine().trim();
                                System.out.print("Titulaire : "); String owner = sc.nextLine().trim();
                                System.out.print("Solde initial : "); double initial = readDouble(sc);
                                System.out.println("Créé : " + format(bank.createAccount(id, owner, initial))); break;
                            case 2:
                                System.out.print("Identifiant : ");
                                System.out.println(format(bank.findAccount(sc.nextLine().trim()))); break;
                            case 3:
                                List<BankAccountRemote> accounts = bank.listAccounts();
                                if (accounts.isEmpty()) System.out.println("Aucun compte.");
                                else for (BankAccountRemote a : accounts) System.out.println(format(a));
                                break;
                            case 4:
                                System.out.print("Identifiant : ");
                                System.out.printf("Solde : %.2f%n", bank.getBalance(sc.nextLine().trim())); break;
                            case 5:
                                System.out.print("Compte : "); String depId = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.deposit(depId, readDouble(sc));
                                System.out.println("Dépôt effectué."); break;
                            case 6:
                                System.out.print("Compte : "); String retId = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.withdraw(retId, readDouble(sc));
                                System.out.println("Retrait effectué."); break;
                            case 7:
                                System.out.print("Compte source : "); String src = sc.nextLine().trim();
                                System.out.print("Compte destinataire : "); String dst = sc.nextLine().trim();
                                System.out.print("Montant : "); bank.transfer(src, dst, readDouble(sc));
                                System.out.println("Virement effectué."); break;
                            case 8:
                                System.out.print("Identifiant du compte : "); BankAccountRemote ref = bank.findAccount(sc.nextLine().trim());
                                System.out.println("1. Consulter  2. Déposer  3. Retirer"); int op = readInt(sc);
                                if (op == 1) System.out.printf("Solde : %.2f%n", ref.getBalance());
                                else if (op == 2) { System.out.print("Montant : "); ref.deposit(readDouble(sc)); System.out.println("Dépôt direct effectué."); }
                                else if (op == 3) { System.out.print("Montant : "); ref.withdraw(readDouble(sc)); System.out.println("Retrait direct effectué."); }
                                else System.out.println("Choix invalide."); break;
                            case 0: System.out.println("Au revoir."); break;
                            default: System.out.println("Choix invalide.");
                        }
                    } catch (Exception e) { System.out.println("Opération refusée : " + e.getMessage()); }
                } while (choice != 0);
            }
        } catch (Exception e) {
            System.err.println("Impossible de contacter le serveur RMI. Vérifiez qu'il est démarré.");
            System.err.println(e.getMessage());
        }
    }
    private static String format(BankAccountRemote a) throws Exception { return a.getId() + " | " + a.getOwner() + " | solde : " + a.getBalance(); }
    private static int readInt(Scanner sc) {
        while (!sc.hasNextInt()) { System.out.print("Entrez un entier : "); sc.next(); }
        int n = sc.nextInt(); sc.nextLine(); return n;
    }
    private static double readDouble(Scanner sc) {
        while (!sc.hasNextDouble()) { System.out.print("Entrez un nombre : "); sc.next(); }
        double n = sc.nextDouble(); sc.nextLine(); return n;
    }
}
