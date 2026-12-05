package tn.isi.banque.service;

import tn.isi.banque.model.BankAccount;
import tn.isi.banque.model.BankAccountRemote;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BankServiceImpl extends UnicastRemoteObject implements BankService {
    private final Map<String, BankAccount> accounts = new HashMap<>();

    public BankServiceImpl() throws RemoteException { super(); }

    @Override public synchronized BankAccountRemote createAccount(String id, String owner, double initialBalance)
            throws RemoteException {
        if (id == null || id.trim().isEmpty() || owner == null || owner.trim().isEmpty())
            throw new RemoteException("Identifiant et titulaire obligatoires.");
        if (accounts.containsKey(id)) throw new RemoteException("Un compte avec cet identifiant existe déjà.");
        if (!Double.isFinite(initialBalance) || initialBalance < 0)
            throw new RemoteException("Le solde initial doit être positif ou nul.");
        BankAccount account = new BankAccount(id, owner, initialBalance);
        accounts.put(id, account);
        return account;
    }

    @Override public synchronized BankAccountRemote findAccount(String id) throws RemoteException {
        BankAccount account = accounts.get(id);
        if (account == null) throw new RemoteException("Compte inexistant : " + id);
        return account;
    }

    @Override public synchronized List<BankAccountRemote> listAccounts() throws RemoteException {
        return new ArrayList<BankAccountRemote>(accounts.values());
    }

    @Override public synchronized double getBalance(String id) throws RemoteException {
        return findAccount(id).getBalance();
    }

    private void validateAmount(double amount) throws RemoteException {
        if (!Double.isFinite(amount) || amount <= 0)
            throw new RemoteException("Le montant doit être strictement positif.");
    }

    @Override public synchronized void deposit(String id, double amount) throws RemoteException {
        validateAmount(amount);
        findAccount(id).deposit(amount);
    }

    @Override public synchronized void withdraw(String id, double amount) throws RemoteException {
        validateAmount(amount);
        BankAccount account = accounts.get(id);
        if (account == null) throw new RemoteException("Compte inexistant : " + id);
        if (amount > account.getBalance()) throw new RemoteException("Solde insuffisant.");
        account.withdraw(amount);
    }

    @Override public synchronized void transfer(String sourceId, String destinationId, double amount)
            throws RemoteException {
        validateAmount(amount);
        if (sourceId == null || destinationId == null || sourceId.equals(destinationId))
            throw new RemoteException("Les deux comptes du virement doivent être distincts.");
        BankAccount source = accounts.get(sourceId);
        BankAccount destination = accounts.get(destinationId);
        if (source == null) throw new RemoteException("Compte inexistant : " + sourceId);
        if (destination == null) throw new RemoteException("Compte inexistant : " + destinationId);
        // Verrouiller les deux comptes dans un ordre stable pour éviter les interblocages.
        // Les opérations directes (deposit/withdraw/getBalance) utilisent les mêmes verrous.
        BankAccount first = source.getId().compareTo(destination.getId()) < 0 ? source : destination;
        BankAccount second = first == source ? destination : source;
        synchronized (first) {
            synchronized (second) {
                if (amount > source.getBalance()) throw new RemoteException("Solde insuffisant.");
                source.debitValidated(amount);
                destination.creditValidated(amount);
            }
        }
    }
}
