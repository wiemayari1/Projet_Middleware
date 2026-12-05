package tn.isi.banque.service;

import tn.isi.banque.model.BankAccountRemote;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface BankService extends Remote {
    BankAccountRemote createAccount(String id, String owner, double initialBalance) throws RemoteException;
    BankAccountRemote findAccount(String id) throws RemoteException;
    List<BankAccountRemote> listAccounts() throws RemoteException;
    double getBalance(String id) throws RemoteException;
    void deposit(String id, double amount) throws RemoteException;
    void withdraw(String id, double amount) throws RemoteException;
    void transfer(String sourceId, String destinationId, double amount) throws RemoteException;
}
