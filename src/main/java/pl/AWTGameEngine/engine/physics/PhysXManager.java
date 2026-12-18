package pl.AWTGameEngine.engine.physics;

import physx.PxTopLevelFunctions;
import physx.common.*;
import physx.cooking.PxCookingParams;
import physx.physics.*;
import pl.AWTGameEngine.components.physics.Vehicle;
import pl.AWTGameEngine.engine.Logger;
import pl.AWTGameEngine.exceptions.DuplicateMaterialException;
import pl.AWTGameEngine.objects.physics.PhysicsMaterial;
import pl.AWTGameEngine.objects.physics.RaycastResult;
import pl.AWTGameEngine.objects.transform.Vector3;
import pl.AWTGameEngine.scenes.Scene;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public final class PhysXManager {

    private static PhysXManager INSTANCE;
    private final static int NUM_THREADS = 8;
    private final static int VERSION = PxTopLevelFunctions.getPHYSICS_VERSION();
    private final PxDefaultAllocator allocator;
    private final PxDefaultErrorCallback errorCb;
    private final PxFoundation foundation;
    private final PxTolerancesScale tolerances;
    private final PxCookingParams cookingParams;
    private final PxPhysics physics;
    private final PxDefaultCpuDispatcher cpuDispatcher;
    private final PxShapeFlags shapeFlags;
    private final PxShapeFlags triggerShapeFlags;
    private final HashMap<Scene, PhysXScene> scenes = new HashMap<>();
    private final HashMap<String, PhysicsMaterial> physicsMaterials = new HashMap<>();

    PhysXManager() {
        allocator = new PxDefaultAllocator();
        errorCb = new PxDefaultErrorCallback();
        foundation = PxTopLevelFunctions.CreateFoundation(VERSION, allocator, errorCb);
        tolerances = new PxTolerancesScale();
        cookingParams = new PxCookingParams(tolerances);
        physics = PxTopLevelFunctions.CreatePhysics(VERSION, foundation, tolerances);
        cpuDispatcher = PxTopLevelFunctions.DefaultCpuDispatcherCreate(NUM_THREADS);
        shapeFlags = new PxShapeFlags((byte) (PxShapeFlagEnum.eSCENE_QUERY_SHAPE.value | PxShapeFlagEnum.eSIMULATION_SHAPE.value));
        triggerShapeFlags = new PxShapeFlags((byte) (PxShapeFlagEnum.eTRIGGER_SHAPE.value));
    }

    public void init() {
        Logger.info("PhysX loaded, version " + getVersionString());
        createMaterial(new PhysicsMaterial("DefaultMaterial", 0.5f, 0.5f, 0.5f));
    }

    public void createPhysXScene(Scene scene) {
        PhysXScene physXScene = new PhysXScene(scene);
        physXScene.init();
        scenes.putIfAbsent(scene, physXScene);
    }

    public void removePhysXScene(Scene scene) {
        scenes.get(scene).destroy();
        scenes.remove(scene);
    }

    public void simulateFrame(Scene scene, double fps) {
        PhysXScene physXScene = scenes.get(scene);
        if(physXScene == null) {
            return;
        }
        float step = 1f / ((float) fps / 6);
        for(Vehicle vehicle : physXScene.vehicles) {
            vehicle.getPxVehicle().step(step, vehicle.getContext());
        }
        physXScene.setPreviousStep(step);
        physXScene.pxScene.simulate(step);
        physXScene.pxScene.fetchResults(true);
    }

    public void registerVehicle(Scene scene, Vehicle vehicle) {
        scenes.get(scene).vehicles.add(vehicle);
    }

    public void createMaterial(PhysicsMaterial material) {
        if(physicsMaterials.containsKey(material.getName())) {
            throw new DuplicateMaterialException(material.getName());
        }
        material.setPxMaterial(physics.createMaterial(material.getStaticFriction(), material.getDynamicFriction(), material.getRestitution()));
        physicsMaterials.put(material.getName(), material);
    }

    private String getVersionString() {
        int versionMajor = VERSION >> 24;
        int versionMinor = (VERSION >> 16) & 0xff;
        int versionMicro = (VERSION >> 8) & 0xff;

        return versionMajor + "." + versionMinor + "." + versionMicro;
    }

    public PxPhysics getPxPhysics() {
        return this.physics;
    }

    public PhysXScene getPhysXScene(Scene scene) {
        return this.scenes.get(scene);
    }

    public CollisionManager getCollisionManager(Scene scene) {
        return this.scenes.get(scene).collisionManager;
    }

    public PxShapeFlags getShapeFlags() {
        return this.shapeFlags;
    }

    public PxShapeFlags getTriggerShapeFlags() {
        return this.triggerShapeFlags;
    }

    public PxCookingParams getCookingParams() {
        return this.cookingParams;
    }

    public PhysicsMaterial getMaterial(String name) {
        return physicsMaterials.get(name);
    }

    public PxMaterial getDefaultMaterial() {
        return getMaterial("DefaultMaterial").getPxMaterial();
    }

    public void cleanup() {
        Logger.info("Cleaning up PhysX objects...");
        for(PhysXScene physXScene : scenes.values()) {
            physXScene.destroy();
        }
        for(PhysicsMaterial material : physicsMaterials.values()) {
            material.getPxMaterial().release();
        }
        physicsMaterials.clear();
        cpuDispatcher.destroy();
        physics.release();
        cookingParams.destroy();
        tolerances.destroy();
        shapeFlags.destroy();
        triggerShapeFlags.destroy();
        foundation.release();
        errorCb.destroy();
        allocator.destroy();
    }

    public static PhysXManager getInstance() {
        if(INSTANCE == null) {
            INSTANCE = new PhysXManager();
            INSTANCE.init();
        }
        return INSTANCE;
    }

    public class PhysXScene {

        private final Scene scene;
        private PxScene pxScene;
        private PxSceneDesc pxSceneDesc;
        private final CollisionManager collisionManager;
        private final List<Vehicle> vehicles = new ArrayList<>();
        private float gravity = -9.807f;
        private double previousStep = 0;

        public PhysXScene(Scene scene) {
            this.scene = scene;
            collisionManager = new CollisionManager(scene);
        }

        public void init() {
            pxSceneDesc = new PxSceneDesc(tolerances);
            pxSceneDesc.setCpuDispatcher(cpuDispatcher);
            pxSceneDesc.setFilterShader(PxTopLevelFunctions.DefaultFilterShader());
            pxSceneDesc.setSolverType(PxSolverTypeEnum.ePGS);
            pxSceneDesc.setSimulationEventCallback(collisionManager);
            pxScene = physics.createScene(pxSceneDesc);
            setGravity(gravity);
        }

        public List<RaycastResult> createRaycast(Vector3 position, Vector3 rotation, float distance) {

            PxVec3 origin = new PxVec3(
                    (float) position.getX(),
                    (float) position.getY(),
                    (float) position.getZ()
            );

            Vector3 forward = Vector3.createForwardVector(rotation);

            PxVec3 direction = new PxVec3(
                    (float) forward.getX(),
                    (float) forward.getY(),
                    (float) forward.getZ()
            );

            PxQueryFilterData filterData = new PxQueryFilterData();
            PxQueryFlags queryFlags = new PxQueryFlags((short) (PxQueryFlagEnum.eSTATIC.value | PxQueryFlagEnum.eDYNAMIC.value));
            filterData.setFlags(queryFlags);

            PxRaycastResult callback = new PxRaycastResult();

            pxScene.raycast(origin, direction, distance, callback, new PxHitFlags((short) PxHitFlagEnum.eDEFAULT.value), filterData);

            List<RaycastResult> results = new ArrayList<>();

            for (int i = 0; i < callback.getNbAnyHits(); i++) {
                RaycastResult result = new RaycastResult();
                PxRaycastHit hit = callback.getAnyHit(i);

                if(hit.getActor() != null) {
                    if(hit.getActor().getName() == null) {
                        continue;
                    }
                    result.setObject(scene.getGameObjectByName(hit.getActor().getName()));
                }

                result.setPosition(new Vector3(hit.getPosition().getX(), hit.getPosition().getY(), hit.getPosition().getZ()));
                result.setDistance(hit.getDistance());
                results.add(result);
            }

            origin.destroy();
            direction.destroy();
            callback.destroy();
            queryFlags.destroy();
            filterData.destroy();

            return results;
        }

        public float getGravity() {
            return this.gravity;
        }

        public void setGravity(float gravity) {
            this.gravity = gravity;
            PxVec3 gravityVector = new PxVec3(0, gravity, 0);
            pxScene.setGravity(gravityVector);
            gravityVector.destroy();
        }

        public double getPreviousStep() {
            return this.previousStep;
        }

        public void setPreviousStep(double previousStep) {
            this.previousStep = previousStep;
        }

        public PxScene getPxScene() {
            return this.pxScene;
        }

        public void destroy() {
            pxScene.release();
            pxSceneDesc.destroy();
        }

    }

}
