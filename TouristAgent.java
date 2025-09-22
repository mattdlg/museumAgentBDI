/*****************************************************************
This files aims at creating Tourist agent in a museum exposing paintings.
The guides follow the Belief-Desir-Intention framework for their architectures.

A tourist always do the visit in a group with a guide (do not travel alone)

croyances : 
    - pense que le tableau/pièce d’intérêt est exposé/ouverte
    - pense que le guide passera par là où ils veulent aller
    - pense qu’ils auront le temps de faire ce qu’ils veulent
    - pense qu’ils pourront poser autant de question qu’ils veulent
    - pense qu’il y aura de la place pour s’arrêter devant le tableau d’intérêt

si pièce fermée / tableau pas là -> modifier les croyances -> modifier les désirs 
(par exemple si on fait qqch de très détaillé le “voir un tableau en particulier” pourrait devenir “voir les tableaux du même auteur”).

2 possible desir of a tourist:

désir : voir le plus de tableaux possible
    - intentions : Ne pas perdre de temps
        - Plans : poser peu de question
        - Demander au guide de changer de tableau (si le groupe reste à un endroit trop longtemps) ?
        - Ne “vagabonde” pas lorsque le groupe passe d’un tableau à l’autre
        - Quand il y a trop de monde devant un tableau, demander au guide de ne pas attendre et de passer au suivant

désir : voir un tableau en particulier
    - Ne pas perdre de temps devant les autres tableaux 
        - même plan que dans le désir précédent
    - S'intéresser à son tableau
        - Poser beaucoup de questions sur le tableau
    - S’arrêter devant le tableau
        - Lorsque la position du tableau est connue, chercher à y aller ?
        - Si trop de monde devant le tableau (croyance change), demander au guide de revenir plus tard ?


 *****************************************************************/

package museumVisit;

import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.Behaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAException;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;

import java.util.*;

public class TouristAgent extends Agent {
	// Definition of the variables that will contains the BDI informations for this agent
	private Hashtable belief; 
    private Hashtable desir;
    private Hashtable intention;
    private Hashtable planLibrary; 

    // The number of paintings the agent wants to see 
    private int targettedNbPaintings;
    // The name of the painting the agent wants to see
    private String paintingTitle;
    // The list of known guide agents
	private AID[] guideAgents;

    // Put agent initializations here
	protected void setup() {
        System.out.println("Hello! Tourist agent "+getAID().getName()+" entered the museum.");

        // Get the number of paintings or the name of the painting the tourist wants to see as a start-up argument
		Object[] args = getArguments();
		if (args != null && args.length > 0) {
            if (args.length == 1) {
                paintingTitle = (String) args[0];
                System.out.println("This group of toursists wants to see "+paintingTitle);
            } else {
                targettedNbPaintings = (int) args[0];
                System.out.println("This group of toursists wants to see "+targettedNbPaintings+" paintings");
            }

			// Add a TickerBehaviour that schedules a request to guide agents every minute
			addBehaviour(new TickerBehaviour(this, 60000) {
				protected void onTick() {
					System.out.println("Trying to find a guide");
					// Update the list of guide agents
					DFAgentDescription template = new DFAgentDescription();
					ServiceDescription sd = new ServiceDescription();
					sd.setType("guide-agent");
					template.addServices(sd);
					try {
						DFAgentDescription[] result = DFService.search(myAgent, template); 
						System.out.println("Found the following guide agents:");
						guideAgents = new AID[result.length];
						for (int i = 0; i < result.length; ++i) {
							guideAgents[i] = result[i].getName();
							System.out.println(guideAgents[i].getName());
						}
					}
					catch (FIPAException fe) {
						fe.printStackTrace();
					}

					// Perform the request
					myAgent.addBehaviour(new RequestPerformer());
				}
			} );
        }
        else {
			// Make the agent terminate
			System.out.println("No target paintings specified");
			doDelete();
		}
    }

    // Put agent clean-up operations here
	protected void takeDown() {
		// Printout a dismissal message
		System.out.println("Tourist-agent "+getAID().getName()+" terminating.");
	}

    /**
	   Inner class RequestPerformer.
	   This is the behaviour used by Book-buyer agents to request seller 
	   agents the target book.
	 */
    private class RequestPerformer extends Behaviour {
        public void action() {
            
        }
        public boolean done() {}
    } // End of inner class RequestPerformer
}
