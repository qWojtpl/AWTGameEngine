package pl.AWTGameEngine.objects.physics;

import physx.physics.PxMaterial;

public class PhysicsMaterial {

    private final String name;
    private final float staticFriction;
    private final float dynamicFriction;
    private final float restitution;

    private PxMaterial pxMaterial;

    public PhysicsMaterial(String name, float staticFriction, float dynamicFriction, float restitution) {
        this.name = name;
        this.staticFriction = staticFriction;
        this.dynamicFriction = dynamicFriction;
        this.restitution = restitution;
    }

    public String getName() {
        return this.name;
    }

    public float getStaticFriction() {
        return this.staticFriction;
    }

    public float getDynamicFriction() {
        return this.dynamicFriction;
    }

    public float getRestitution() {
        return this.restitution;
    }

    public PxMaterial getPxMaterial() {
        return this.pxMaterial;
    }

    public void setPxMaterial(PxMaterial pxMaterial) {
        this.pxMaterial = pxMaterial;
    }

}
