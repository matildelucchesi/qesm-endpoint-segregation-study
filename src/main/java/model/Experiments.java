package model;
import org.oristool.petrinet.Marking;
import org.oristool.petrinet.PetriNet;

import petrinet.Endpoint1_replicas;

public class Experiments {
    public ServiceClass serviceclass1, serviceclass2;
    public Platform platform;
    public int result; //non so se int è il tipo giusto

    public Experiments(Platform p, ServiceClass s1, ServiceClass s2, int result) {
        this.platform = p;
        this.serviceclass1 = s1;
        this.serviceclass2 = s2;
        this.result = result;
    }

    public int addExperiment(Platform platform, ServiceClass s1) {
        PetriNet p=new PetriNet();
        Marking m=new Marking();
        Endpoint1_replicas net=new Endpoint1_replicas();
        net.build(p, m, s1, platform);

        //
        //
        return result;
    }
}
