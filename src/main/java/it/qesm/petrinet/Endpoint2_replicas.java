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

import it.qesm.model.Platform;
import it.qesm.model.ServiceClass;

public final class Endpoint2_replicas {
  private Endpoint2_replicas() {
  }

  public static void build(PetriNet net, Marking marking,  ServiceClass s, Platform p) {

    //Generating Nodes
    Place ArrivalRate2 = net.addPlace("ArrivalRate2");
    Place AtService2 = net.addPlace("AtService2");
    Place AtStart = net.addPlace("AtStart");
    Place Capacity = net.addPlace("Capacity");
    Place Pool = net.addPlace("Pool");
    Place Replicas = net.addPlace("Replicas");
    Place RequestPending2 = net.addPlace("RequestPending2");
    Place ServiceRate2 = net.addPlace("ServiceRate2");
    Transition accept2 = net.addTransition("accept2");
    Transition arrival2 = net.addTransition("arrival2");
    Transition reject2 = net.addTransition("reject2");
    Transition service2 = net.addTransition("service2");
    Transition t0 = net.addTransition("t0");

    //Generating Connectors
    net.addInhibitorArc(Pool, reject2);
    net.addPrecondition(RequestPending2, reject2);
    net.addPostcondition(arrival2, RequestPending2);
    net.addPrecondition(AtService2, service2);
    net.addPostcondition(accept2, AtService2);
    net.addPrecondition(AtStart, t0);
    net.addPrecondition(RequestPending2, accept2);
    net.addPostcondition(service2, Pool);
    net.addPrecondition(Pool, accept2);

    //Generating Properties
    marking.setTokens(ArrivalRate2, s.getArrivalRate());
    marking.setTokens(AtService2, 0);
    marking.setTokens(AtStart, 1);
    marking.setTokens(Capacity, p.getCapacity());
    marking.setTokens(Pool, p.getCapacity()*p.getReplicas());
    marking.setTokens(Replicas, p.getReplicas());
    marking.setTokens(RequestPending2, 0);
    marking.setTokens(ServiceRate2, s.getServiceRate());
    accept2.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    accept2.addFeature(new Priority(0));
    arrival2.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("ArrivalRate2", net)));
    reject2.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    reject2.addFeature(new Priority(0));
    service2.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("min(Replicas,AtService2)*ServiceRate2/100", net)));
    t0.addFeature(new PostUpdater("Pool=Replicas*Capacity", net));
    t0.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    t0.addFeature(new Priority(1));
  }
}
