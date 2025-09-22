/*****************************************************************
This files aims at creating Guide agent in a museum exposing paintings.
The guides follow the Belief-Desir-Intention framework for their architectures.

A guide only do the visit for one group of tourists at a time. A visit lasts for
max x minutes. At the end of a visit, the guide accompany the group back to the entry 
of the museum and take an other group for the next visit.

Here are the BDI behaviour of the agent : 

croyance : 
    - pense que toutes les pièces et tous les tableaux sont ouverts tant qu’il n’a pas vu un endroit fermé.
    - connaît la localisation de tous les tableaux
    - Avant de parler aux clients, pense que leurs désirs sont équivalents au sien
    - pense qu’il n’y aura pas trop de monde et qu’il pourra prendre le chemin qu’il envisage
    - prévoit de ne pas passer plus de y secondes devant un tableau
    - durée de la visite = x secondes (le temps de faire une boucle entrée - entrée)
    - connaît un “chemin de base” par lequel il passe si tout va bien ?

si pièce fermée / tableau pas là -> modifier les croyances -> modifier les désirs.

2 possible desir of a tourist agent: 
désir: maximiser le nombre de tableaux vus
    - intentions : optimiser le flux de personnes 
        - plans: s’il y a trop de monde devant un tableau ou dans une pièce, passer au suivant 
        - Si trop de monde dès la première pièce faire la visite dans un ordre différent de “l’ordre de base)
        - demander aux autres guides qu’ils croisent les endroits où il y a du monde pour les éviter
        - demander aux guides déjà devant un tableau s’ils vont bientôt partir
    - être rapide
        - ne pas prendre plus d’une question si dépassement des y secondes devant un tableau
        - ne donne pas beaucoup d’explication sur les tableaux 
        - si un tableau en vu est libre et que le groupe n’y est pas encore allé, y aller.

désir: guide expert d’un tableau / d’une pièce : s’attarde à cette endroit
    - intentions : être instructif 
        - plans: poser des questions / donner des explications aux touristes devant le tableau
        - prendre plus de temps que les y secondes prévues
    - se diriger vers la cible
        - quoi qu’il arrive, prendre un chemin menant vers ce tableau
        - attendre que le tableau soit libre même s’il y a du monde devant (ou au moins rester dans la même pièce)
        - s’assurer d’être assez tôt à la cible (pas en fin de visite) -> ne pas s’arrêter à trop de tableau avant 
        (ex : environ 5min à la cible, si le groupe met trop de temps au départ, alors sauter des tableaux pour aller plus vite vers la cible)


 *****************************************************************/

package museumVisit;

import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import java.util.*;
import java.util.stream.Collectors;

public class GuideAgent extends Agent {
    // Definition of the variables that will contains the BDI informations for this agent
    // public static final int ROOMS = 3;
    public static final int NUM_PAINTINGS = 25;
    public static final Integer MAX_TIME_VISIT = 600000; // 10 minutes

    // Definition of the list of paintings in the museum
    public static final Paintings[] PAINTINGS_LIST = {
        new Paintings(1, "Starry Night", "Vincent van Gogh", "Post-Impressionism"),
        new Paintings(2, "Mona Lisa", "Leonardo da Vinci", "Renaissance"),
        new Paintings(3, "The Persistence of Memory", "Salvador Dalí", "Surrealism"),
        new Paintings(4, "The Scream", "Edvard Munch", "Expressionism"),
        new Paintings(5, "Girl with a Pearl Earring", "Johannes Vermeer", "Baroque"),
        new Paintings(6, "Guernica", "Pablo Picasso", "Cubism"),
        new Paintings(7, "The Night Watch", "Rembrandt", "Baroque"),
        new Paintings(8, "The Kiss", "Gustav Klimt", "Symbolism"),
        new Paintings(9, "American Gothic", "Grant Wood", "Regionalism"),
        new Paintings(10, "Water Lilies", "Claude Monet", "Impressionism"),
        new Paintings(11, "Impression, Sunrise", "Claude Monet", "Impressionism"),
        new Paintings(12, "The Last Supper", "Leonardo da Vinci", "Religious Art"),
        new Paintings(13, "The Birth of Venus", "Sandro Botticelli", "Renaissance"),
        new Paintings(14, "The Dream", "Henri Rousseau", "Naïve Art"),
        new Paintings(15, "The Elephants", "Salvador Dalí", "Surrealism"),
        // More paintings from the same author but with different domains
        new Paintings(16, "Self-Portrait", "Vincent van Gogh", "Portrait"),
        new Paintings(17, "Irises", "Vincent van Gogh", "Post-Impressionism"),
        new Paintings(18, "The Old Guitarist", "Pablo Picasso", "Blue Period"),
        new Paintings(19, "Les Demoiselles d'Avignon", "Pablo Picasso", "Cubism"),
        new Paintings(20, "Woman with a Parasol", "Claude Monet", "Impressionism"),
        new Paintings(21, "The Red Vineyard", "Vincent van Gogh", "Post-Impressionism"),
        new Paintings(22, "The Weeping Woman", "Pablo Picasso", "Surrealism"),
        new Paintings(23, "The Sacrament of the Last Supper", "Salvador Dalí", "Religious Art"),
        new Paintings(24, "The Madonna of the Carnation", "Leonardo da Vinci", "Religious Art"),
        new Paintings(25, "Portrait of Adele Bloch-Bauer I", "Gustav Klimt", "Symbolism")
    };
    Map<String, Long> countByDomain = Arrays.stream(PAINTINGS_LIST)
    .collect(Collectors.groupingBy(Paintings::getDomain, Collectors.counting()));

    // time the agent takes, on average, to present a paintings
    private int single_painting_time;
    // Number of paintings a guide can talk about
    private long paintingsInExpertDomain;

	private Hashtable belief; 
    private Hashtable desir;
    private Hashtable intention;
    private Hashtable planLibrary; 

    // The domain in which the agent is an expert
    private String expertDomain;

    // Put agent initializations here
	protected void setup() {
        System.out.println("Hello! Guide agent "+getAID().getName()+" is ready.");

        // Get the number of paintings or the name of the painting the tourist wants to see as a start-up argument
		Object[] args = getArguments();
		if (args != null && args.length > 0) {
            expertDomain = (String) args[0];
            if (expertDomain.equals("generalKnowledge")) {
                paintingsInExpertDomain = NUM_PAINTINGS;
                System.out.println("This guide can talk about most of the paintings without going into details");
                single_painting_time = 30000; // 30 sec per paintings
            } else {
                paintingsInExpertDomain = countByDomain.get(expertDomain);
                System.out.println("This guide is an expert of "+expertDomain+", he can present "+paintingsInExpertDomain+" paintings.");
                single_painting_time = 120000; // 2 min per paintings
            }
        }
        belief = new Hashtable();

        belief.put("nbPaintingExposed", NUM_PAINTINGS);
        belief.put("maxPaintingTime", paintingsInExpertDomain);
        belief.put("maxVisitTime", MAX_TIME_VISIT);
        
        // Register the guide service in the yellow pages
		DFAgentDescription dfd = new DFAgentDescription();
		dfd.setName(getAID());
		ServiceDescription sd = new ServiceDescription();
		sd.setType("guide-agent");
		sd.setName("JADE-museum-visit");
		dfd.addServices(sd);
		try {
			DFService.register(this, dfd);
		}
		catch (FIPAException fe) {
			fe.printStackTrace();
		}
    }

    // Put agent clean-up operations here
	protected void takeDown() {
		// Deregister from the yellow pages
		try {
			DFService.deregister(this);
		}
		catch (FIPAException fe) {
			fe.printStackTrace();
		}
        // Printout a dismissal message
		System.out.println("Guide-agent "+getAID().getName()+" terminating.");
	}
}
