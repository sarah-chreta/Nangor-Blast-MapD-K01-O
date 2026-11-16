package nangorblast.core;

public record Position(int row, int col){

    public Position step(Direction d){
        return new Position(row + d.dRow(), col + d.dCol());
    }

    public int manhattanTo(Position other){
        return Math.abs(row - other.row) + Math.abs(col - other.col);
    }

    @Override
    public String toString(){
        return "(" + row + "," + col + ")";
    }
}