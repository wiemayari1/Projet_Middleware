package tn.isi.banque.model;
import java.rmi.Remote; import java.rmi.RemoteException;
public interface BankAccountRemote extends Remote { String getId() throws RemoteException; String getOwner() throws RemoteException; double getBalance() throws RemoteException; void deposit(double amount) throws RemoteException; void withdraw(double amount) throws RemoteException; }
