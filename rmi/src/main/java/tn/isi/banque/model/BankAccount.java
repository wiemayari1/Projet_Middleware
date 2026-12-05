package tn.isi.banque.model;
import java.rmi.RemoteException; import java.rmi.server.UnicastRemoteObject;
/** Compte exporte comme objet distant. */
public class BankAccount extends UnicastRemoteObject implements BankAccountRemote {
 private final String id, owner; private double balance;
 public BankAccount(String id,String owner,double balance)throws RemoteException{super();this.id=id;this.owner=owner;this.balance=balance;}
 public String getId(){return id;} public String getOwner(){return owner;} public synchronized double getBalance(){return balance;}
 public synchronized void deposit(double a)throws RemoteException{validate(a);balance+=a;}
 public synchronized void withdraw(double a)throws RemoteException{validate(a);if(a>balance)throw new RemoteException("Solde insuffisant.");balance-=a;}
 public synchronized void creditValidated(double a){balance+=a;} public synchronized void debitValidated(double a){balance-=a;}
 private static void validate(double a)throws RemoteException{if(!Double.isFinite(a)||a<=0)throw new RemoteException("Le montant doit être strictement positif et fini.");}
 public synchronized String toString(){return id+" | "+owner+" | solde : "+balance;}
}
