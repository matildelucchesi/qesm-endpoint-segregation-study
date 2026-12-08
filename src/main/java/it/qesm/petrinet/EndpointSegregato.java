package it.qesm.petrinet;

import java.math.BigDecimal;
import org.oristool.models.pn.PostUpdater;
import org.oristool.models.pn.Priority;
import org.oristool.models.stpn.MarkingExpr;
import org.oristool.models.stpn.trees.StochasticTransitionFeature;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;
import org.oristool.petrinet.Place;
import org.oristool.petrinet.Transition;
import it.qesm.model.ServiceClass;
import it.qesm.model.Platform;

/**
 * Un endpoint con le proprie repliche (modello 1EndpointOnSegregatedResourcePool_replicas.xpn).
 * Posti e transizioni hanno il numero dell'endpoint nel nome (ArrivalRate1, service2, ...),
 * cosi' le reward sono le stesse del pool condiviso.
 */
public final class EndpointSegregato {
  private EndpointSegregato() {
  }

  public static void build(PetriNet net, Marking marking, int endpoint, ServiceClass s, Platform p) {
    String n = Integer.toString(endpoint);

    //Generating Nodes
    Place ArrivalRate = net.addPlace("ArrivalRate" + n);
    Place AtService = net.addPlace("AtService" + n);
    Place AtStart = net.addPlace("AtStart");
    Place Capacity = net.addPlace("Capacity");
    Place Pool = net.addPlace("Pool");
    Place Replicas = net.addPlace("Replicas");
    Place RequestPending = net.addPlace("RequestPending" + n);
    Place ServiceRate = net.addPlace("ServiceRate" + n);
    Transition accept = net.addTransition("accept" + n);
    Transition arrival = net.addTransition("arrival" + n);
    Transition reject = net.addTransition("reject" + n);
    Transition service = net.addTransition("service" + n);
    Transition t0 = net.addTransition("t0");

    //Generating Connectors
    net.addInhibitorArc(Pool, reject);
    net.addPrecondition(RequestPending, reject);
    net.addPostcondition(arrival, RequestPending);
    net.addPrecondition(AtService, service);
    net.addPostcondition(accept, AtService);
    net.addPrecondition(AtStart, t0);
    net.addPrecondition(RequestPending, accept);
    net.addPostcondition(service, Pool);
    net.addPrecondition(Pool, accept);

    //Generating Properties
    marking.setTokens(ArrivalRate, s.getArrivalRate());
    marking.setTokens(AtService, 0);
    marking.setTokens(AtStart, 1);
    marking.setTokens(Capacity, p.getCapacity());
    marking.setTokens(Pool, p.getCapacity()*p.getReplicas());
    marking.setTokens(Replicas, p.getReplicas());
    marking.setTokens(RequestPending, 0);
    marking.setTokens(ServiceRate, s.getServiceRate());
    accept.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    accept.addFeature(new Priority(0));
    arrival.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("ArrivalRate" + n, net)));
    reject.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    reject.addFeature(new Priority(0));
    service.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("min(Replicas,AtService" + n + ")*ServiceRate" + n + "/100", net)));
    t0.addFeature(new PostUpdater("Pool=Replicas*Capacity", net));
    t0.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    t0.addFeature(new Priority(1));
  }
}
