import model.Constants;
import model.Experiments;
import model.EndpointType;
import model.Platform;
import model.ServiceClass;

public class Main {
    public static void main(String[] args){
        //int result=0;
        Experiments e=new Experiments();
        /* 
        //esperimenti endpoint 1
        e.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY);
        e.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY);
        e.arrivalRateEffects(Constants.ARRIVAL_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1);
        e.serviceRateEffects(Constants.SERVICE_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1);
        */
        /* 
        //esperimenti endpoint 2?
        e.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY);
        e.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY);
        e.arrivalRateEffects(Constants.ARRIVAL_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1);
        e.serviceRateEffects(Constants.SERVICE_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1);
        */


         
        // Esperimenti sul singolo endpoint scelto.
        EndpointType endpoint = EndpointType.ENDPOINT2;
        e.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
        e.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
        e.arrivalRateEffects(Constants.ARRIVAL_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1, endpoint);
        e.serviceRateEffects(Constants.SERVICE_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1, endpoint);
        


        //capacità va lasciata invariata a 5?
        /*for (int capacity=1;capacity<=5;capacity++){
            for (int replicas=1; replicas<=5; replicas++){
                Platform p = new Platform(capacity, replicas);
                for(int arrivalRate=1; arrivalRate<=4; arrivalRate++){ //fare for anche per serviceRate per vedere come varia?
                    for(int serviceRate=5; serviceRate<=50; serviceRate+=5){
                        ServiceClass s1=new ServiceClass(arrivalRate, serviceRate, requirements);
                        ServiceClass s2=new ServiceClass(arrivalRate, 50, requirements);
                        Experiments e=new Experiments(p,s1, s2, result);
                        e.result=e.addExperiment(p, s1, capacity, replicas, arrivalRate, serviceRate);
                        e.result=e.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY);
                    }
                }
            }
        }*/
    }
}
