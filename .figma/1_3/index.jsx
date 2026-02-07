import React from 'react';

import styles from './index.module.scss';

const Component = () => {
  return (
    <div className={styles.frame11}>
      <div className={styles.frame10}>
        <div className={styles.frame3}>
          <div className={styles.autoWrapper}>
            <p className={styles.text}>素材</p>
            <div className={styles.frame2}>
              <div className={styles.frame}>
                <p className={styles.a}>‹</p>
              </div>
              <div className={styles.frame}>
                <p className={styles.a}>›</p>
              </div>
            </div>
          </div>
          <div className={styles.houseSvgFill}>
            <img src="../image/mlcbms2k-6imxftq.svg" className={styles.houseSvg} />
          </div>
          <div className={styles.autoWrapper2}>
            <p className={styles.text2}>小房子</p>
            <div className={styles.overlayBorder}>
              <p className={styles.text3}>简单</p>
            </div>
          </div>
        </div>
        <div className={styles.frame4}>
          <p className={styles.text4}>确定</p>
        </div>
        <div className={styles.autoWrapper3}>
          <div className={styles.frame5}>
            <div className={styles.button}>
              <p className={styles.text5}>退出</p>
            </div>
            <div className={styles.button}>
              <p className={styles.text5}>设置</p>
            </div>
          </div>
          <div className={styles.frame9}>
            <div className={styles.frame6}>
              <p className={styles.text6}>颜色</p>
            </div>
            <div className={styles.frame7}>
              <p className={styles.text7}>橡皮擦</p>
            </div>
            <div className={styles.frame8}>
              <div className={styles.button2}>
                <p className={styles.text8}>简单</p>
              </div>
              <div className={styles.button3}>
                <p className={styles.text8}>中等</p>
              </div>
              <div className={styles.button3}>
                <p className={styles.text8}>困难</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Component;
