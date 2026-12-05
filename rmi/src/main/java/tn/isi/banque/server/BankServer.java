
package tn.isi.banque.server;

import tn.isi.banque.service.BankService;
import tn.isi.banque.service.BankServiceImpl;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.RemoteException;

public class BankServer {
    public static void main(String[] args) {
        try {
            BankService service = new BankServiceImpl();

            service.createAccount("C001", "Ali", 1000.0);
            service.createAccount("C002", "Sana", 500.0);

            Registry registry;

            try {
                registry = LocateRegistry.createRegistry(1099);
            } catch (RemoteException e) {
                registry = LocateRegistry.getRegistry(1099);
            }

            registry.rebind("BankService", service);

            System.out.println("Serveur bancaire RMI démarré sur le port 1099.");
            System.out.println("Service publié : BankService");

            // Maintenir le serveur actif
            synchronized (BankServer.class) {
                BankServer.class.wait();
            }

        } catch (Exception e) {
            System.err.println("Erreur au démarrage du serveur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
