package com.lld.chess;
import java.util.*;

public class ChessGame {
  public enum Color { WHITE, BLACK }
  public enum PieceType { KING,QUEEN,ROOK,BISHOP,KNIGHT,PAWN }
  public enum Status { IN_PROGRESS,CHECK,CHECKMATE,STALEMATE,DRAW }
  public record Square(int row,int col){}
  public record Piece(PieceType type,Color color){}
  private final Piece[][] board=new Piece[8][8]; private Color turn=Color.WHITE; private Status status=Status.IN_PROGRESS;
  public ChessGame(){board[0]=back(Color.BLACK);board[1]=pawns(Color.BLACK);board[6]=pawns(Color.WHITE);board[7]=back(Color.WHITE);for(int r=0;r<8;r++)board[r][r]=board[r][r];}
  private Piece[] back(Color c){return new Piece[]{new Piece(PieceType.ROOK,c),new Piece(PieceType.KNIGHT,c),new Piece(PieceType.BISHOP,c),new Piece(PieceType.QUEEN,c),new Piece(PieceType.KING,c),new Piece(PieceType.BISHOP,c),new Piece(PieceType.KNIGHT,c),new Piece(PieceType.ROOK,c)};}
  private Piece[] pawns(Color c){Piece[] p=new Piece[8];for(int i=0;i<8;i++)p[i]=new Piece(PieceType.PAWN,c);return p;}
  public synchronized boolean move(Square from,Square to){if(status==Status.CHECKMATE||status==Status.STALEMATE||status==Status.DRAW)return false;if(!in(from)||!in(to))return false;Piece p=board[from.row()][from.col()];if(p==null||p.color()!=turn)return false;if(!pseudoLegal(p,from,to)||board[to.row()][to.col()]!=null&&board[to.row()][to.col()].color()==turn)return false;Piece captured=board[to.row()][to.col()];board[to.row()][to.col()]=p;board[from.row()][from.col()]=null;if(isInCheck(turn)){board[from.row()][from.col()]=p;board[to.row()][to.col()]=captured;return false;}turn=turn==Color.WHITE?Color.BLACK:Color.WHITE;if(hasNoLegalMoves(turn))status=isInCheck(turn)?Status.CHECKMATE:Status.STALEMATE;else status=isInCheck(turn)?Status.CHECK:Status.IN_PROGRESS;return true;}
  private boolean pseudoLegal(Piece p,Square f,Square t){
    int dr=t.row()-f.row(), dc=t.col()-f.col();
    int ar=Math.abs(dr), ac=Math.abs(dc);
    return switch(p.type()) {
      case KING -> ar<=1 && ac<=1;
      case QUEEN -> ar==0 || ac==0 || ar==ac;
      case ROOK -> ar==0 || ac==0;
      case BISHOP -> ar==ac;
      case KNIGHT -> ar*ac==2;
      case PAWN -> {
        int dir=p.color()==Color.WHITE?-1:1;
        int start=p.color()==Color.WHITE?6:1;
        yield dc==0 && dr==dir && board[t.row()][t.col()]==null
          || dc==0 && dr==2*dir && f.row()==start
             && board[f.row()+dir][f.col()]==null && board[t.row()][t.col()]==null
          || ac==1 && dr==dir && board[t.row()][t.col()]!=null
             && board[t.row()][t.col()].color()!=p.color();
      }
    };
  }
  private boolean in(Square s){return s.row()>=0&&s.row()<8&&s.col()>=0&&s.col()<8;}
  private boolean isInCheck(Color c){Square king=null;for(int r=0;r<8;r++)for(int col=0;col<8;col++)if(board[r][col]!=null&&board[r][col].color()==c&&board[r][col].type()==PieceType.KING)king=new Square(r,col);if(king==null)return true;Color enemy=c==Color.WHITE?Color.BLACK:Color.WHITE;for(int r=0;r<8;r++)for(int col=0;col<8;col++){Piece p=board[r][col];if(p!=null&&p.color()==enemy&&pseudoLegal(p,new Square(r,col),king))return true;}return false;}
  private boolean hasNoLegalMoves(Color c){for(int r=0;r<8;r++)for(int col=0;col<8;col++){Piece p=board[r][col];if(p!=null&&p.color()==c)for(int tr=0;tr<8;tr++)for(int tc=0;tc<8;tc++)if(pseudoLegal(p,new Square(r,col),new Square(tr,tc))){Piece dest=board[tr][tc];Piece from=board[r][col];if(dest==null||dest.color()!=c){board[tr][tc]=from;board[r][col]=null;boolean safe=!isInCheck(c);board[r][col]=from;board[tr][tc]=dest;if(safe)return false;}}}return true;}
  public Piece pieceAt(Square s){return in(s)?board[s.row()][s.col()]:null;} public Color turn(){return turn;} public Status status(){return status;}
}
