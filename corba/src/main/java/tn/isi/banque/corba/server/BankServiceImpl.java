package tn.isi.banque.corba.server;
import Banque.*; import org.omg.PortableServer.POA; import java.util.*;
/** Service CORBA. Le service conserve les servants comptes et renvoie leurs references IOR. */
public class BankServiceImpl extends BankServicePOA {
 private final POA poa; private final Map<String,CompteServant> comptes=new LinkedHashMap<>(); private final Map<String,Compte> refs=new LinkedHashMap<>();
 public BankServiceImpl(POA poa){this.poa=poa;}
 private Compte trouver(String id)throws BanqueErreur{Compte c=refs.get(id);if(c==null)throw new BanqueErreur("Compte inexistant : "+id);return c;}
 private void valider(double m)throws BanqueErreur{if(!Double.isFinite(m)||m<=0)throw new BanqueErreur("Le montant doit être strictement positif et fini.");}
 private Compte ajouter(String id,String t,double s)throws BanqueErreur{try{CompteServant servant=new CompteServant(id,t,s);Compte ref=CompteHelper.narrow(poa.servant_to_reference(servant));comptes.put(id,servant);refs.put(id,ref);return ref;}catch(Exception e){throw new BanqueErreur("Impossible d'exporter le compte : "+e.getMessage());}}
 public synchronized Compte creerCompte(String id,String titulaire,double solde)throws BanqueErreur{if(id==null||id.trim().isEmpty()||titulaire==null||titulaire.trim().isEmpty())throw new BanqueErreur("Identifiant et titulaire obligatoires.");if(refs.containsKey(id))throw new BanqueErreur("Un compte avec cet identifiant existe déjà.");if(!Double.isFinite(solde)||solde<0)throw new BanqueErreur("Solde initial invalide.");return ajouter(id,titulaire,solde);}
 public synchronized Compte rechercherCompte(String id)throws BanqueErreur{return trouver(id);}
 public synchronized Compte[] listerComptes(){return refs.values().toArray(new Compte[0]);}
 public synchronized double consulterSolde(String id)throws BanqueErreur{return trouver(id).consulterSolde();}
 public synchronized void deposer(String id,double m)throws BanqueErreur{valider(m);trouver(id).deposer(m);}
 public synchronized void retirer(String id,double m)throws BanqueErreur{valider(m);trouver(id).retirer(m);}
 public synchronized void virer(String src,String dst,double m)throws BanqueErreur{
  valider(m);
  if(src==null||dst==null||src.equals(dst))throw new BanqueErreur("Les deux comptes du virement doivent être distincts.");
  CompteServant source=comptes.get(src), destination=comptes.get(dst);
  if(source==null)throw new BanqueErreur("Compte inexistant : "+src);
  if(destination==null)throw new BanqueErreur("Compte inexistant : "+dst);
  // Même ordre de verrouillage pour tous les virements : évite les interblocages.
  CompteServant first=src.compareTo(dst)<0?source:destination;
  CompteServant second=first==source?destination:source;
  synchronized(first){
   synchronized(second){
    if(m>source.consulterSolde())throw new BanqueErreur("Solde insuffisant.");
    source.debit(m);
    destination.credit(m);
   }
  }
 }
}
