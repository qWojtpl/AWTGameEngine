package pl.AWTGameEngine.exceptions;

public class DuplicateMaterialException extends RuntimeException {

    public DuplicateMaterialException(String materialName) {
        super("Material with name " + materialName + " exists!");
    }

}
