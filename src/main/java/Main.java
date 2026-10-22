import model.Experiments;
import model.Platform;
import model.ServiceClass;

public class Main {
    public static void main(String[] args){
        int result=0;
        String requirements = null;
        //capacità va lasciata invariata a 5?
        for (int capacity=1;capacity<=5;capacity++){
            for (int replicas=1; replicas<=5; replicas++){
                Platform p = new Platform(capacity, replicas);
                for(int arrivalRate=1; arrivalRate<=4; arrivalRate++){ //fare for anche per serviceRate per vedere come varia?
                    for(int serviceRate=1; serviceRate<=4; serviceRate++){
                        ServiceClass s1=new ServiceClass(arrivalRate, serviceRate, requirements, "If(Pool==0,ArrivalRate1,0);If(AtService1<Replicas,Replicas-AtService1,0)");
                        ServiceClass s2=new ServiceClass(arrivalRate, 50, requirements, "");
                        Experiments e=new Experiments(p,s1, s2, result);
                        e.result=e.addExperiment(p, s1, capacity, replicas, arrivalRate, serviceRate);
                    }
                }
            }
        }
    }
}
