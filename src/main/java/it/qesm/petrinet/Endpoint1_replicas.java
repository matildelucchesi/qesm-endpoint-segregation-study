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

public final class Endpoint1_replicas {
  private Endpoint1_replicas() {
  }

  public static void build(PetriNet net, Marking marking, ServiceClass s, Platform p) {

    //Generating Nodes
    Place ArrivalRate1 = net.addPlace("ArrivalRate1");
    Place AtService1 = net.addPlace("AtService1");
    Place AtStart = net.addPlace("AtStart");
    Place Capacity = net.addPlace("Capacity");
    Place Pool = net.addPlace("Pool");
    Place Replicas = net.addPlace("Replicas");
    Place RequestPending1 = net.addPlace("RequestPending1");
    Place ServiceRate1 = net.addPlace("ServiceRate1");
    Transition accept1 = net.addTransition("accept1");
    Transition arrival1 = net.addTransition("arrival1");
    Transition reject1 = net.addTransition("reject1");
    Transition service1 = net.addTransition("service1");
    Transition t0 = net.addTransition("t0");

    //Generating Connectors
    net.addInhibitorArc(Pool, reject1);
    net.addPrecondition(RequestPending1, reject1);
    net.addPostcondition(arrival1, RequestPending1);
    net.addPrecondition(AtService1, service1);
    net.addPostcondition(accept1, AtService1);
    net.addPrecondition(AtStart, t0);
    net.addPrecondition(RequestPending1, accept1);
    net.addPostcondition(service1, Pool);
    net.addPrecondition(Pool, accept1);

    //Generating Properties
    marking.setTokens(ArrivalRate1, s.getArrivalRate());
    marking.setTokens(AtService1, 0);
    marking.setTokens(AtStart, 1);
    marking.setTokens(Capacity, p.getCapacity());
    marking.setTokens(Pool, p.getCapacity()*p.getReplicas());
    marking.setTokens(Replicas, p.getReplicas());
    marking.setTokens(RequestPending1, 0);
    marking.setTokens(ServiceRate1, s.getServiceRate());
    accept1.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    accept1.addFeature(new Priority(0));
    arrival1.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("ArrivalRate1", net)));
    reject1.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    reject1.addFeature(new Priority(0));
    service1.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("min(Replicas,AtService1)*ServiceRate1/100", net)));
    t0.addFeature(new PostUpdater("Pool=Replicas*Capacity", net));
    t0.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    t0.addFeature(new Priority(1));
  }
}
