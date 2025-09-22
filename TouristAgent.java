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
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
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

    // Put agent initializations here
	protected void setup() {
        System.out.println("Hello! Tourist agent "+getAID().getName()+" entered the museum.");

        // Get the number of paintings or the name of the painting the tourist wants to see as a start-up argument
		Object[] args = getArguments();
		if (args != null && args.length > 0) {
            if (args.length == 1) {
                paintingTitle = (String) args[0];
                System.out.println("This group of tourists wants to see "+paintingTitle);
                desir.put(new Integer(1), "See a painting in particular");
            } else {
                targettedNbPaintings = (int) args[0];
                System.out.println("This group of tourists wants to see "+targettedNbPaintings+" paintings");
                desir.put(new Integer(1), "See a desired number of paintings");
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
                    if (paintingTitle != null) {
                        myAgent.addBehaviour(new RequestPaintingExpertPerformer());
                    } else {
                        myAgent.addBehaviour(new RequestMultiPaintingsPerformer());
                    }
					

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
	   Inner class RequestPaintingExpertPerformer.
	   This is the behaviour used by Book-buyer agents to request seller 
	   agents the target book.
	 */
    private class RequestPaintingExpertPerformer extends Behaviour {
        private AID bestGuide; // The guide that best correspond to what the tourist is looking for 
		private int bestPrice;  // The best offered price
        private AID bestSecondaryGuide; // best guide that cannot present the targetted paintings but some of the same author
		private int bestSecondaryPrice;  // The best offered price from secondary guides
        private String author; // the author corresponding to the painting
        private int repliesCnt = 0; // The counter of replies from guide agents
		private MessageTemplate mt; // The template to receive replies
		private int step = 0; // step of the action

        public void action() {
            switch (step) {
			case 0:
                // Send the cfp to all sellers
				ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
				for (int i = 0; i < guideAgents.length; ++i) {
					cfp.addReceiver(guideAgents[i]);
				} 
                cfp.setContent(paintingTitle);
				cfp.setConversationId("search-for-guide");
				cfp.setReplyWith("cfp"+System.currentTimeMillis()); // Unique value
				myAgent.send(cfp);
				// Prepare the template to get proposals
				mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
						MessageTemplate.MatchInReplyTo(cfp.getReplyWith()));
				step = 1;
				break;
            case 1:
                // Receive all proposals/refusals from seller agents
				ACLMessage reply = myAgent.receive(mt);
				if (reply != null) {
					// Reply received
					if (reply.getPerformative() == ACLMessage.PROPOSE) {
						// This is an offer 
                        String replyContent[] = reply.getContent().split("-");
                        String mainMsg = replyContent[0];
                        if (mainMsg.equals(paintingTitle)) {
                            int price = Integer.parseInt(replyContent[1]);
                            if (bestGuide == null || price < bestPrice) {
                                // This is the best offer at present
                                bestPrice = price;
                                bestGuide = reply.getSender();
                            }
                        } else {
                            // The agent propose to show paintings from the same author that he knows.
                            int price = Integer.parseInt(replyContent[1]);
                            if (bestSecondaryGuide == null || price < bestSecondaryPrice) {
                                // This is the best offer at present
                                author = mainMsg;
                                bestSecondaryPrice = price;
                                bestSecondaryGuide = reply.getSender();
                            }
                        }
						repliesCnt++;
					}

					if (repliesCnt >= guideAgents.length) {
						// We received all replies
						step = 2; 
					}
				}
				else {
					block();
				}
                break;
            case 2:
                if (bestGuide != null) {
                    // desir can be pursuit as the guide can match this desir
					System.out.println("Best offer received from agent "+bestGuide.getName()+" for "+bestPrice);
					// Send the acceptation to the guide that provided the best offer to start the visit
					ACLMessage order = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
					order.addReceiver(bestGuide);
					order.setContent(paintingTitle);
					order.setConversationId("search-for-guide");
					order.setReplyWith("order"+System.currentTimeMillis());
					myAgent.send(order);
					// Prepare the template to get the purchase order reply
					mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
							MessageTemplate.MatchInReplyTo(order.getReplyWith()));
					step = 3;
				}
                else if (bestSecondaryGuide != null) {
                    // need to update the desir as no agent can show him the painting.
                    desir.put(new Integer(2), desir.get(1));
                    desir.replace(1, "See other paintings associated to the targetted painting's author");
                    System.out.println("Best secondary offer received from agent "+bestSecondaryGuide.getName()+" for "+bestPrice);
					// Send the acceptation to the guide that provided the best offer to start the visit
					ACLMessage order = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
					order.addReceiver(bestSecondaryGuide);
					order.setContent(author);
					order.setConversationId("search-for-guide");
					order.setReplyWith("order"+System.currentTimeMillis());
					myAgent.send(order);
					// Prepare the template to get the purchase order reply
					mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
							MessageTemplate.MatchInReplyTo(order.getReplyWith()));
					step = 3;
                }
                else {
                     System.out.println("No guide found");
                     step = 3;
                }
                break;
            }
        }
        public boolean done() {
            if (step == 2 && bestGuide == null && bestSecondaryGuide == null) {
				System.out.println("Attempt failed: No guide available for the visit");
			}
			return ((step == 2 && bestGuide == null && bestSecondaryGuide == null) || step == 6);
        }
    } // End of inner class RequestPaintingExpertPerformer

    /**
	   Inner class RequestMultiPaintingsPerformer.
	   This is the behaviour used by Book-buyer agents to request seller 
	   agents the target book.
	 */
    private class RequestMultiPaintingsPerformer extends Behaviour {
        private AID bestGuide; // The guide that best correspond to what the tourist is looking for 
		private int bestPrice;  // The best offered price
        private AID bestSecondaryGuide; // best guide that cannot present the targetted paintings but some of the same author
		private int bestSecondaryPrice;  // The best offered price from secondary guides
        private int newPaintingsNb; // if the targetted number cannot be performed, this becomes the new target
        private int repliesCnt = 0; // The counter of replies from guide agents
		private MessageTemplate mt; // The template to receive replies
		private int step = 0; // step of the action

        public void action() {
            switch (step) {
			case 0:
                // Send the cfp to all sellers
				ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
				for (int i = 0; i < guideAgents.length; ++i) {
					cfp.addReceiver(guideAgents[i]);
				} 
                cfp.setContent(Integer.toString(targettedNbPaintings));
				cfp.setConversationId("search-for-guide");
				cfp.setReplyWith("cfp"+System.currentTimeMillis()); // Unique value
				myAgent.send(cfp);
				// Prepare the template to get proposals
				mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
						MessageTemplate.MatchInReplyTo(cfp.getReplyWith()));
				step = 1;
				break;
            case 1:
                // Receive all proposals/refusals from seller agents
				ACLMessage reply = myAgent.receive(mt);
				if (reply != null) {
					// Reply received
					if (reply.getPerformative() == ACLMessage.PROPOSE) {
						// This is an offer 
                        String replyContent[] = reply.getContent().split("-");
                        Integer mainMsg =  Integer.parseInt(replyContent[0]);
                        if (mainMsg >= targettedNbPaintings) {
                            int price = Integer.parseInt(replyContent[1]);
                            if (bestGuide == null || price < bestPrice) {
                                // This is the best offer at present
                                bestPrice = price;
                                bestGuide = reply.getSender();
                            }
                        } else {
                            // The agent propose to show some paintings even if it is inferior to the requested number (minimum diff of 2)
                            int price = Integer.parseInt(replyContent[1]);
                            if (bestSecondaryGuide == null || price < bestSecondaryPrice) {
                                // This is the best offer at present
                                newPaintingsNb = mainMsg;
                                bestSecondaryPrice = price;
                                bestSecondaryGuide = reply.getSender();
                            }
                        }
						repliesCnt++;
					}

					if (repliesCnt >= guideAgents.length) {
						// We received all replies
						step = 2; 
					}
				}
				else {
					block();
				}
                break;
            case 2:
                if (bestGuide != null) {
                    // desir can be pursuit as the guide can match this desir
					System.out.println("Best offer received from agent "+bestGuide.getName()+" for "+bestPrice);
					// Send the acceptation to the guide that provided the best offer to start the visit
					ACLMessage order = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
					order.addReceiver(bestGuide);
					order.setContent(paintingTitle);
					order.setConversationId("search-for-guide");
					order.setReplyWith("order"+System.currentTimeMillis());
					myAgent.send(order);
					// Prepare the template to get the purchase order reply
					mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
							MessageTemplate.MatchInReplyTo(order.getReplyWith()));
					step = 3;
				}
                else if (bestSecondaryGuide != null) {
                    // need to update the desir as no agent can show him the painting.
                    desir.put(new Integer(2), desir.get(1));
                    desir.replace(1, "See a small number of paintings");
                    System.out.println("Best secondary offer received from agent "+bestSecondaryGuide.getName()+" for "+bestPrice);
					// Send the acceptation to the guide that provided the best offer to start the visit
					ACLMessage order = new ACLMessage(ACLMessage.ACCEPT_PROPOSAL);
					order.addReceiver(bestSecondaryGuide);
					order.setContent(Integer.toString(newPaintingsNb));
					order.setConversationId("search-for-guide");
					order.setReplyWith("order"+System.currentTimeMillis());
					myAgent.send(order);
					// Prepare the template to get the purchase order reply
					mt = MessageTemplate.and(MessageTemplate.MatchConversationId("search-for-guide"),
							MessageTemplate.MatchInReplyTo(order.getReplyWith()));
					step = 3;
                }
                else {
                     System.out.println("No guide found");
                     step = 3;
                }
                break;
            }
        }
        public boolean done() {
            if (step == 2 && bestGuide == null && bestSecondaryGuide == null) {
				System.out.println("Attempt failed: No guide available for the visit");
			}
			return ((step == 2 && bestGuide == null && bestSecondaryGuide == null) || step == 6);
        }
    } // End of inner class RequestMultiPaintingsPerformer
} 
