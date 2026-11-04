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

public final class Endpointcondivisi {
  private Endpointcondivisi() {
  }

  public static void build(PetriNet net, Marking marking, ServiceClass s1, ServiceClass s2, Platform p) {

    //Generating Nodes
    Place ArrivalRate1 = net.addPlace("ArrivalRate1");
    Place ArrivalRate2 = net.addPlace("ArrivalRate2");
    Place AtService1 = net.addPlace("AtService1");
    Place AtService2 = net.addPlace("AtService2");
    Place AtStart = net.addPlace("AtStart");
    Place Capacity = net.addPlace("Capacity");
    Place Pool = net.addPlace("Pool");
    Place Replicas = net.addPlace("Replicas");
    Place RequestPending1 = net.addPlace("RequestPending1");
    Place RequestPending2 = net.addPlace("RequestPending2");
    Place ServiceRate1 = net.addPlace("ServiceRate1");
    Place ServiceRate2 = net.addPlace("ServiceRate2");
    Transition accept1 = net.addTransition("accept1");
    Transition accept2 = net.addTransition("accept2");
    Transition arrival1 = net.addTransition("arrival1");
    Transition arrival2 = net.addTransition("arrival2");
    Transition reject1 = net.addTransition("reject1");
    Transition reject2 = net.addTransition("reject2");
    Transition service1 = net.addTransition("service1");
    Transition service2 = net.addTransition("service2");
    Transition t0 = net.addTransition("t0");

    //Generating Connectors
    net.addInhibitorArc(Pool, reject1);
    net.addInhibitorArc(Pool, reject2);
    net.addPostcondition(service1, Pool);
    net.addPostcondition(arrival2, RequestPending2);
    net.addPostcondition(arrival1, RequestPending1);
    net.addPrecondition(AtStart, t0);
    net.addPostcondition(service2, Pool);
    net.addPrecondition(RequestPending1, accept1);
    net.addPostcondition(accept2, AtService2);
    net.addPrecondition(RequestPending1, reject1);
    net.addPrecondition(RequestPending2, reject2);
    net.addPostcondition(accept1, AtService1);
    net.addPrecondition(RequestPending2, accept2);
    net.addPrecondition(AtService2, service2);
    net.addPrecondition(Pool, accept2);
    net.addPrecondition(AtService1, service1);
    net.addPrecondition(Pool, accept1);

    //Generating Properties
    marking.setTokens(ArrivalRate1, s1.getArrivalRate());
    marking.setTokens(ArrivalRate2, s2.getArrivalRate());
    marking.setTokens(AtService1, 0);
    marking.setTokens(AtService2, 0);
    marking.setTokens(AtStart, 1);
    marking.setTokens(Capacity, p.getCapacity());
    marking.setTokens(Pool, p.getCapacity()*p.getReplicas());
    marking.setTokens(Replicas, p.getReplicas());
    marking.setTokens(RequestPending1, 0);
    marking.setTokens(RequestPending2, 0);
    marking.setTokens(ServiceRate1, s1.getServiceRate());
    marking.setTokens(ServiceRate2, s2.getServiceRate());
    accept1.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    accept1.addFeature(new Priority(0));
    accept2.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    accept2.addFeature(new Priority(0));
    arrival1.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("ArrivalRate1", net)));
    arrival2.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("ArrivalRate2", net)));
    reject1.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    reject1.addFeature(new Priority(0));
    reject2.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    reject2.addFeature(new Priority(0));
    service1.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("min(Replicas,AtService1+AtService2)*AtService1/(AtService1+AtService2)*ServiceRate1/100", net)));
    service2.addFeature(StochasticTransitionFeature.newExponentialInstance(new BigDecimal("1"), MarkingExpr.from("min(Replicas, AtService1+AtService2)*AtService2/(AtService1+AtService2)*ServiceRate2/100", net)));
    t0.addFeature(new PostUpdater("Pool=Replicas*Capacity", net));
    t0.addFeature(StochasticTransitionFeature.newDeterministicInstance(new BigDecimal("0"), MarkingExpr.from("1", net)));
    t0.addFeature(new Priority(1));
  }
}
