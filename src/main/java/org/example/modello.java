class ServiceClass{
    public double arrivalRate;
    public int serviceRate; //25 per endpoint 1, 50 per endpoint 2. va variato nel main o resta così?
    public String requirements; //requirements cosa è? va nel costruttore?

    public ServiceClass(double arrivalRate, int serviceRate, String requirements){
        this.arrivalRate=arrivalRate;
        this.serviceRate=serviceRate;
        this.requirements=requirements;
    }
}

class Experiments{
    public ServiceClass serviceclass1, serviceclass2;   
    public Platform platform; 
    public int result; //non so se int è il tipo giusto

    public Experiments(Platform p, ServiceClass s1, ServiceClass s2, int result){
        this.platform=p;
        this.serviceclass1=s1;
        this.serviceclass2=s2;
        this.result=result;
    }
    public int addExperiment(ServiceClass s1, ServiceClass s2){
        // capire come fare esperimento
        //
        //
        return result;
    }
}

class Platform{
    public int capacity;
    public int replicas;
    public Platform(int capacity, int replicas){
        this.capacity=capacity;
        this.replicas=replicas;
    }
}

class Reward{ //questa classe quando e perchè va usata?
    public String reward; //string perchè il reward è qualcosa tipo If(Pool==0,ArrivalRate1+ArrivalRate2,0);If(AtService1+AtService2<Replicas,Replicas-AtService1-AtService2,0)
    public int state; //state l'ha messo il prof ma non ho capito a che serve
    public Reward (String reward, int state){
        this.reward=reward;
        this.state=state;
    }
}