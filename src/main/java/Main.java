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
                for(int arrivalStep=1; arrivalStep<=10; arrivalStep++){ //fare for anche per serviceRate per vedere come varia?
                    double arrivalRate = arrivalStep / 10.0;
                    ServiceClass s1=new ServiceClass(arrivalRate, 25, requirements);
                    ServiceClass s2=new ServiceClass(arrivalRate, 50, requirements);
                    Experiments e=new Experiments(p,s1, s2, result);
                    e.result=e.addExperiment(s1,s2);
                }
            }
        }
    }
}
