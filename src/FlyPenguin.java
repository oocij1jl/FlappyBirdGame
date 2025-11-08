import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.*;

public class FlyPenguin extends JPanel implements ActionListener, KeyListener {
    //게임창 너비&높이 변수
    int boardWidth = 320;
    int boardHeight = 640;
    // 게임 시간 추가 (1차 과제)
    long startTime;

    //이미지 변수
    Image startbackgroundImg;
    Image backgroundImg;
    Image birdImg;
    Image topPipeImg;
    Image bottomPipeImg;


    //시작 화면 추가(2차과제)
    boolean isStartScreen = true;

    public static void main(String[] args) throws Exception {
        // 창 크기 변수
        int boardWidth = 320;
        int boardHeight = 640;

        //새창 만들기
        JFrame frame = new JFrame("Fly Penguin");
        frame.setSize(boardWidth, boardHeight); // 창 사이즈
        frame.setLocationRelativeTo(null); // 창을 화면 가운데 띄우기
        frame.setResizable(false);// 사용자 맘대로 창크기 조절 못하게 하는거
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // 창 닫으면 실행 종료

        FlyPenguin flyPenguin = new FlyPenguin(); // FlyPenguin의 객체 생성
        frame.add(flyPenguin); // 프레임에 객체 넣기
        frame.pack(); // 정해둔 대로 창 크기 설정됨
        flyPenguin.requestFocus(); // 키보드 입력을 수신받기 위해 포커스 맞추기
        frame.setVisible(true); // 창 보이기
    }

    //새 초기 위치 + 새 크기
    int birdX = boardWidth/8;
    int birdY = boardWidth/2;
    int birdWidth = 34;
    int birdHeight = 24;

    class Bird {
        int x = birdX;
        int y = birdY;
        int width = birdWidth;
        int height = birdHeight;
        Image img; // 새 이미지 저장

        Bird(Image img) {
            this.img = img; // 이미지 받아서 새 이미지 초기화
        }
    }

    //파이프 초기 위치 & 크기
    int pipeX = boardWidth;
    int pipeY = 0;
    int pipeWidth = 64;  //scaled by 1/6
    int pipeHeight = 512;

    class Pipe {
        int x = pipeX;
        int y = pipeY;
        int width = pipeWidth;
        int height = pipeHeight;
        Image img; // 파이프 이미지 저장
        boolean passed = false; // 새의 파이프 통과 여부 저장

        Pipe(Image img) {
            this.img = img; // 이미지 받아서 파이프 이미지 초기화
        }
    }

    //게임에 필요한것들
    Bird bird; // Bird class의 하위 객체
    int velocityX = -4; //파이프를 왼쪽으로 옮기기 like 새가 오른쪽으로
    int velocityY = 0; //새 위아래 속도
    int gravity = 1; //중력을 위한 변수
    int pipeDelay = 1500; //초기에는 파이프가 1.5초 간격으로 생성 되게함 1500밀리초
    final int MIN_PIPE_DELAY = 500; // 최소 파이프 생성 간격 (ms)
    int delayDecreaseStep = 200; // 간격 감소량 0.2초
    int lastPipeUpdateTime = 0;

    ArrayList<Pipe> pipes; // 생성된 파이프 저장용

    Timer gameLoop; //타이머의 객체 1초에 60번 겜 동작 실행
    Timer placePipeTimer; // 새로운 파이프를 일정간격으로 생성
    boolean gameOver = false; // 게임오버 판정용 변수
    double score = 0; // 스코어 변수// 마지막 점수
    double bestScore = 0; // 최고 점수

    JButton GotoFirstButton; // 처음으로 버튼

    Clip backgroundMusicClip; // 배경음악 클립
    Clip gameoverMusicClip; // 게임 오버시 음악
    Clip jumpSoundClip;

    //FlyPenguin class의 객체 초기설정
    FlyPenguin() {
        setPreferredSize(new Dimension(boardWidth, boardHeight)); //JFrame.pack() 호출할때 설정한 창크기로 해주는거
        setFocusable(true); // 키보드 입력 가능하게 해주기
        addKeyListener(this); // 키 누르고 떼는거 감지, this = 현재 객체

        //이미지 가져오기
        startbackgroundImg = new ImageIcon(getClass().getResource("./startBg.png")).getImage();
        backgroundImg = new ImageIcon(getClass().getResource("./Bg.png")).getImage();
        birdImg = new ImageIcon(getClass().getResource("./penguin.png")).getImage();
        topPipeImg = new ImageIcon(getClass().getResource("./toppipe.png")).getImage();
        bottomPipeImg = new ImageIcon(getClass().getResource("./bottompipe.png")).getImage();

        bird = new Bird(birdImg); // 새 객체 초기화 하기
        pipes = new ArrayList<Pipe>(); // 파이프 리스트 초기화 하기

        //파이프를 생성해주는 타이머
        // daley : 1.5초 마다 실행되는 타이머를 만들기
        placePipeTimer = new Timer(pipeDelay, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // Code to be executed
                placePipes(); // 새로운 파이프를 화면에 배치하는 매소드
            }
        });
        placePipeTimer.start(); // 타이머 실행, 1.5초 마다 actionPerformed 실행

        //game timer
        gameLoop = new Timer(1000/60, this); //1초에 60번 actionPerformed 호출
        gameLoop.start();
        //게임 시간 추가 (1차 과제)
        startTime = System.currentTimeMillis();

        // 처음으로 버튼 만듦
        GotoFirstButton = new JButton("처음으로");

        GotoFirstButton.addActionListener(e -> GotoFirst());
        GotoFirstButton.setBounds((boardWidth - 120) / 2, boardHeight / 2 + 40, 120, 30);
        setLayout(null);
        GotoFirstButton.setVisible(false);
        add(GotoFirstButton);

        // 음악 파일 로드하기
        try {
            // 배경음악 로드
            AudioInputStream backgroundAudio = AudioSystem.getAudioInputStream(getClass().getResource("/BGM.wav"));
            backgroundMusicClip = AudioSystem.getClip();
            backgroundMusicClip.open(backgroundAudio);

            // 점프 효과음 로드
            AudioInputStream jumpAudio = AudioSystem.getAudioInputStream(getClass().getResource("/cartoonJump.wav"));
            jumpSoundClip = AudioSystem.getClip();
            jumpSoundClip.open(jumpAudio);

            //게임오버음악 로드
            AudioInputStream gameoverAudio = AudioSystem.getAudioInputStream(getClass().getResource("/gameover.wav"));
            gameoverMusicClip = AudioSystem.getClip();
            gameoverMusicClip.open(gameoverAudio);

        } catch (Exception e) {
            e.printStackTrace(); // 예외 처리
        }
    }

    // 파이프 속도 올리는 매소드
    void updatePipeSpeed() {
        // 현재 게임 경과 시간 계산
        long elapsedTime = (System.currentTimeMillis() - startTime) / 1000; // 현재시간 - 시작시간 / 1000->  초 단위로 바꾸는거

        if (elapsedTime > 0 && elapsedTime % 20 == 0 && lastPipeUpdateTime != elapsedTime ) {
            // 20초마다 간격 감소
            if (pipeDelay > MIN_PIPE_DELAY) {
                pipeDelay -= delayDecreaseStep; // 간격을 감소
                System.out.println("파이프 딜레이 감소: " + pipeDelay + "ms"); // 디버깅용 로그
                restartPipeTimer(pipeDelay); // 타이머 재시작
            }
            lastPipeUpdateTime = (int) elapsedTime; // 마지막에 업데이트 된 시간 저장
        }
    }

    // 새로운 파이프 타이머
    void restartPipeTimer(int newDelay) {
        placePipeTimer.stop(); // 기존 타이머 중지
        placePipeTimer = new Timer(newDelay, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                placePipes(); // 새로운 파이프를 생성
            }
        });
        placePipeTimer.start(); // 새 타이머 시작
    }

    //파이프 두기
    void placePipes() {
        //(0-1) * pipeHeight/2. 랜덤이 0이면 파이프 높이 최소, 1이면 최대
        // 0 -> -128 (pipeHeight/4) 0일때 128 올라감
        // 1 -> -128 - 256 (pipeHeight/4 - pipeHeight/2) = -3/4 pipeHeight 1일때 384 올라감
        int randomPipeY = (int) (pipeY - pipeHeight/4 - Math.random()*(pipeHeight/2));
        // randomPipeY : 기본Y위치(0) - 파이프 높이 1/4 만큼 올림 - 0~1 * 파이프 높이 절반 = 0~256 사이만큼 파이프 높이 가능
        int openingSpace = boardHeight/4;

        //위쪽 파이프 생성
        Pipe topPipe = new Pipe(topPipeImg); // 파이프 객체 생성
        topPipe.y = randomPipeY; // 위치 설정
        pipes.add(topPipe); // 파이프 리스트에 추가

        // 아래쪽 파이프 생성 (위와 같음)
        Pipe bottomPipe = new Pipe(bottomPipeImg);
        bottomPipe.y = topPipe.y  + pipeHeight + openingSpace;
        pipes.add(bottomPipe);
    }

    //배경음악 반복하는 메소드
    public void startBackgroundMusic() {
        if (!backgroundMusicClip.isRunning()) { // 음악이 재생 중이 아니면
            backgroundMusicClip.setFramePosition(0); // 음악을 처음부터 시작
            backgroundMusicClip.loop(Clip.LOOP_CONTINUOUSLY); // 반복 재생
        }
    }

    //배경음악 멈추는 매소드
    public void stopBackgroundMusic() {
        if(backgroundMusicClip.isRunning()) {
            backgroundMusicClip.stop();
        }
    }

    //draw 호출해서 게임화면 보이게 하는 매소드
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        draw(g);
    }

    // 배경, 새, 파이프, 점수 표시 등등.. 이것저것 하는 매소드
    public void draw(Graphics g) {
        // 시작 화면 추가 (2차 과제)
        if (isStartScreen) {

            GotoFirstButton.setVisible(false);
            g.drawImage(startbackgroundImg, 0, 0, this.boardWidth, this.boardHeight, null);

            g.setColor(Color.white);
            // 시작안내
            g.setFont(new Font("Arial", Font.PLAIN, 24));
            g.drawString("Press SPACE to Start", boardWidth / 8, boardHeight / 2);

            // 최고점수 출력하기
            if (bestScore > 0) {

                g.setFont(new Font("Arial", Font.PLAIN,24));
                FontMetrics fontMetrics = g.getFontMetrics();
                String bestscoreText = "Best Score: " + (int) bestScore;
                int bestScoreX = (boardWidth - fontMetrics.stringWidth(bestscoreText)) / 2;
                int bestScoreY = boardHeight / 2 + 50;
                g.drawString(bestscoreText, bestScoreX, bestScoreY);
            }

            backgroundMusicClip.start();
            backgroundMusicClip.setFramePosition(0);
            return;
        }
        super.paintComponent(g);

        //배경
        g.drawImage(backgroundImg, 0, 0, this.boardWidth, this.boardHeight, null);

        //새
        g.drawImage(birdImg, bird.x, bird.y, bird.width, bird.height, null);

        //파이프
        for (int i = 0; i < pipes.size(); i++) {
            Pipe pipe = pipes.get(i);
            g.drawImage(pipe.img, pipe.x, pipe.y, pipe.width, pipe.height, null);
        }

        //점수표시
        g.setColor(Color.white);

        g.setFont(new Font("Arial", Font.BOLD, 32));

        //게임 시간 추가 (1차 과제)
        long elapsedTime = (System.currentTimeMillis() - startTime) / 1000; // 초 단위
        String timeDisplay = String.format("%02d:%02d", elapsedTime / 60, elapsedTime % 60); //MM:SS 형식

        if (gameOver) {
            FontMetrics fontMetrics = g.getFontMetrics(); // 화면 중앙에 글씨가 오게 하려고 FontMetrics 사용함
            String gameoverText = "GAME OVER";
            int gameoverX = (boardWidth - fontMetrics.stringWidth(gameoverText)) / 2;
            g.drawString(gameoverText, gameoverX, 210);

            String scoreText = "Score: " + String.valueOf((int) score);
            int scoreX = (boardWidth - fontMetrics.stringWidth(scoreText)) / 2;
            g.drawString(scoreText, scoreX, 250);

            String timeText = "Time: " + timeDisplay;
            int timeX = (boardWidth - fontMetrics.stringWidth(timeText)) / 2;
            g.drawString(timeText, timeX, 290);
        }
        else {
            g.drawString("Score: " + String.valueOf((int) score), 10, 35); // 우상단에 두고싶으면 x=140으로 변경하면됨
            g.drawString("Time: " + timeDisplay, 10, 75);
        }

    }

    //새, 파이프 움직임, 충돌 감지하는 매소드
    public void move() {
        //bird
        velocityY += gravity;
        bird.y += velocityY;
        bird.y = Math.max(bird.y, 0); //새에 중력 적용 + 창 위쪽 까지로 제한

        //pipes
        for (int i = 0; i < pipes.size(); i++) {
            Pipe pipe = pipes.get(i);
            pipe.x += velocityX;

            if (!pipe.passed && bird.x > pipe.x + pipe.width) {
                score += 0.5; // 파이프 2개니까 0.5 (0.5*2) 파이프당 1
                pipe.passed = true;
            }

            if (collision(bird, pipe)) {
                gameOver = true;
            }
        }

        if (bird.y > boardHeight) {
            gameOver = true;
        }
    }

    // 충돌 여부 확인
    boolean collision(Bird a, Pipe b) {
        return a.x < b.x + b.width &&   //새 좌상단 모서리가 파이프 우상단 모서리에 안닿음
                a.x + a.width > b.x &&   //새 우상단 모서리가 파이프 왼쪽위 모서리 지나감
                a.y < b.y + b.height &&  //새 좌상단 모서리가 파이프 좌하단 모서리에 안닿음
                a.y + a.height > b.y;    //새 좌하단 모서리가 파이프 좌상단 모서리 지나감
    }

    //게임오버 후 처음으로 가는 매소드
    public void GotoFirst(){
        //다 초기화 & 게임 시작
        // 게임 시간 추가 (1차 과제)
        isStartScreen = true;
        GotoFirstButton.setVisible(false);
        gameoverMusicClip.stop();

        //설정 초기화
        bird.y = birdY;
        velocityY = 0;
        pipes.clear();
        gameOver = false;
        score = 0;

        //파이프 딜레이 초기화
        pipeDelay = 1500;
        restartPipeTimer(pipeDelay);

        //여기서는 일단 타이머 멈춰두기
        gameLoop.stop();
        placePipeTimer.stop();
        GotoFirstButton.setVisible(false); // 버튼 숨기기

        startBackgroundMusic();

        //화면 다시 그리기
        revalidate();
        repaint();
    }

    // 게임루프 타이머 정의
    @Override
    public void actionPerformed(ActionEvent e) { //called every x milliseconds by gameLoop timer
        if(isStartScreen) {
            return;
        }
        move();
        repaint();

        if (gameOver) {
            placePipeTimer.stop();
            gameLoop.stop();
            stopBackgroundMusic();

            // 현재점수를 최고점수와 비교하기
            if (score > bestScore) {
                bestScore = score;
            }

            // "처음으로" 버튼 보이기
            GotoFirstButton.setBounds((boardWidth - 120) / 2, boardHeight / 2 + 40, 120, 30);
            GotoFirstButton.setVisible(true);

            gameoverMusicClip.setFramePosition(0); // 시작 지점으로 되돌리기
            gameoverMusicClip.start();
        }
        else  {
            startBackgroundMusic(); // 배경음악 상태 체크 및 유지
            updatePipeSpeed(); // 파이프 속도 빠르게 업데이트
        }
    }

    // 키 입력 이벤트 처리
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            // 점프 효과음 재생
            jumpSoundClip.setFramePosition(0); // 시작 지점으로 되돌리기
            jumpSoundClip.start();

            // 점프하는거 (중력을 (-) 해서 위로 올라감)
            velocityY = -9;

            // 시작 화면 추가 (2차 과제)
            if (isStartScreen) {
                isStartScreen = false;
                startTime = System.currentTimeMillis();
                pipes.clear();

                placePipeTimer.start();
                gameLoop.start();
                return;
            }

            // 게임 오버되면 스페이스바 멈춤
            if (gameOver) {
                return;
            }
        }
    }


    @Override
    public void keyTyped(KeyEvent e) {}

    @Override
    public void keyReleased(KeyEvent e) {}
}
