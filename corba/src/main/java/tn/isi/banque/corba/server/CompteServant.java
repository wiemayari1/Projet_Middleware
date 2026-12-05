package tn.isi.banque.corba.server;
import Banque.BanqueErreur; import Banque.ComptePOA;
/** Servant individuel du compte CORBA. */
public class CompteServant extends ComptePOA {
 private final String id,titulaire; private double solde;
 public CompteServant(String id,String titulaire,double solde){this.id=id;this.titulaire=titulaire;this.solde=solde;}
 public String id(){return id;} public String titulaire(){return titulaire;}
 public synchronized double consulterSolde(){return solde;}
 private void valider(double m)throws BanqueErreur{if(!Double.isFinite(m)||m<=0)throw new BanqueErreur("Le montant doit être strictement positif et fini.");}
 public synchronized void deposer(double m)throws BanqueErreur{valider(m);solde+=m;}
 public synchronized void retirer(double m)throws BanqueErreur{valider(m);if(m>solde)throw new BanqueErreur("Solde insuffisant.");solde-=m;}
 synchronized void debit(double m){solde-=m;} synchronized void credit(double m){solde+=m;}
}
