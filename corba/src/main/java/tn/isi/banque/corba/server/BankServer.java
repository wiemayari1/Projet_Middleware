package tn.isi.banque.corba.server;

import Banque.BankService;
import Banque.BankServiceHelper;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;

public class BankServer {
    public static void main(String[] args) {
        try {
            ORB orb = ORB.init(args, null);
            POA rootPoa = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
            rootPoa.the_POAManager().activate();

            BankServiceImpl servant = new BankServiceImpl(rootPoa);
            servant.creerCompte("C001", "Ali", 1000.0);
            servant.creerCompte("C002", "Sana", 500.0);

            BankService ref = BankServiceHelper.narrow(rootPoa.servant_to_reference(servant));
            NamingContextExt naming = NamingContextExtHelper.narrow(
                    orb.resolve_initial_references("NameService"));
            naming.rebind(naming.to_name("BankService"), ref);

            System.out.println("Serveur bancaire CORBA démarré.");
            System.out.println("Service publié dans le Naming Service : BankService");
            orb.run();
        } catch (Exception e) {
            System.err.println("Erreur au démarrage du serveur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}
