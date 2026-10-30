import model.Constants;
import model.Experiments;
import model.EndpointType;
import model.Platform;
import model.ServiceClass;

public class Main {
    public static void main(String[] args){
        //int result=0;
        Experiments e=new Experiments();
        
        EndpointType endpoint=EndpointType.ENDPOINT1;
        //EndpointType endpoint = EndpointType.ENDPOINT2;
        //EndpointType endpoint = EndpointType.SHARED_ENDPOINTS;
        e.replicaEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
        e.capacityEffects(Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, endpoint);
        e.arrivalRateEffects(Constants.ARRIVAL_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.SERVICE_RATE1, endpoint);
        e.serviceRateEffects(Constants.SERVICE_RATE2,Constants.MAX_REPLICAS, Constants.MAX_CAPACITY, Constants.ARRIVAL_RATE1, endpoint);
    }
}
